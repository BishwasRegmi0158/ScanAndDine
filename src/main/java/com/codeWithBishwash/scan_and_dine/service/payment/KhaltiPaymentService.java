package com.codeWithBishwash.scan_and_dine.service.payment;

import com.codeWithBishwash.scan_and_dine.dto.payment.KhaltiInitiateApiResponse;
import com.codeWithBishwash.scan_and_dine.dto.payment.KhaltiInitiateResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.payment.KhaltiLookupApiResponse;
import com.codeWithBishwash.scan_and_dine.dto.payment.KhaltiPaymentStatusResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.bill.Bill;
import com.codeWithBishwash.scan_and_dine.entity.payment.PaymentTransaction;
import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentMethod;
import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentStatus;
import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentTransactionStatus;
import com.codeWithBishwash.scan_and_dine.exception.InvalidOrderRequestException;
import com.codeWithBishwash.scan_and_dine.exception.PaymentGatewayException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.payment.PaymentTransactionMapper;
import com.codeWithBishwash.scan_and_dine.repository.bill.BillRepository;
import com.codeWithBishwash.scan_and_dine.repository.payment.PaymentTransactionRepository;
import com.codeWithBishwash.scan_and_dine.service.bill.GuestBillService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.UUID;

// Business rules around Khalti. Every operation locks the BILL row first, then loads the attempt,
// so cash, staff, guest and the return callback can never modify the same bill at once.
@Service
@RequiredArgsConstructor
@Slf4j
public class KhaltiPaymentService {

    private static final long KHALTI_MIN_AMOUNT_PAISA = 1000L; // Rs. 10
    private static final int MAX_PIDX_LENGTH = 100;

    private final BillRepository billRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final KhaltiClient khaltiClient;
    private final GuestBillService guestBillService;
    private final PaymentTransactionMapper paymentMapper;


    @Transactional
    public KhaltiInitiateResponseDto initiateForStaff(UUID billId, UUID restaurantId, UUID staffId) {
        return initiate(billId, restaurantId, staffId);
    }

    @Transactional
    public KhaltiInitiateResponseDto initiateForGuest(UUID restaurantId, String guestToken) {
        UUID billId = guestBillService.resolveBillId(restaurantId, guestToken);
        return initiate(billId, restaurantId, null); // null staff id = started by the guest
    }

    private KhaltiInitiateResponseDto initiate(UUID billId, UUID restaurantId, UUID staffId) {
        Bill bill = lockBill(billId, restaurantId);

        if (bill.getPaymentStatus() == PaymentStatus.PAID) {
            return paymentMapper.toBillAlreadyPaidDto(bill);
        }
        if (bill.getPaymentMethod() == PaymentMethod.CREDIT || bill.getRegularCustomer() != null) {
            throw new InvalidOrderRequestException("This bill is on credit and can't be paid through Khalti");
        }
        if (bill.getTotal() < KHALTI_MIN_AMOUNT_PAISA) {
            throw new InvalidOrderRequestException("Khalti needs a bill of at least Rs. 10. Please pay this one another way");
        }

        // Double-tap / second device safe: if a live link exists, sync it with Khalti and reuse it.
        Optional<PaymentTransaction> active =
                transactionRepository.findByBillIdAndStatus(bill.getId(), PaymentTransactionStatus.INITIATED);
        if (active.isPresent()) {
            PaymentTransaction existing = active.get();
            reconcile(existing, bill); // may complete, expire or cancel it (flushed inside)

            if (bill.getPaymentStatus() == PaymentStatus.PAID) {
                return paymentMapper.toBillAlreadyPaidDto(bill);
            }
            if (existing.getStatus() == PaymentTransactionStatus.INITIATED) {
                log.info("Reusing active Khalti attempt {} for bill {}", existing.getId(), bill.getBillNumber());
                return paymentMapper.toInitiateResponseDto(bill, existing, true);
            }
            // The old attempt ended (expired/cancelled): fall through and start a fresh one.
        }

        KhaltiInitiateApiResponse api = khaltiClient.initiate(
                bill.getTotal(), bill.getBillNumber(), "Bill " + bill.getBillNumber());

        PaymentTransaction tx = transactionRepository.save(PaymentTransaction.builder()
                .restaurant(bill.getRestaurant())
                .bill(bill)
                .paymentMethod(PaymentMethod.KHALTI)
                .pidx(api.pidx())
                .amount(bill.getTotal())
                .paymentUrl(api.paymentUrl())
                .expiresAt(computeExpiry(api))
                .initiatedByStaffId(staffId)
                .initiatedAt(Instant.now())
                .build());

        log.info("Khalti attempt {} created for bill {} (amount={}, by {})",
                tx.getId(), bill.getBillNumber(), tx.getAmount(), staffId != null ? "staff " + staffId : "guest");

        return paymentMapper.toInitiateResponseDto(bill, tx, false);
    }


    // Called when Khalti sends the guest's browser back. We NEVER trust the URL parameters:
    // only the pidx is used, and the truth comes from Khalti's lookup API.
    @Transactional
    public KhaltiPaymentStatusResponseDto verifyFromReturn(String pidx) {
        if (pidx == null || pidx.isBlank() || pidx.length() > MAX_PIDX_LENGTH) {
            throw new InvalidOrderRequestException("Invalid payment reference");
        }
        UUID billId = transactionRepository.findBillIdByPidx(pidx)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));

        Bill bill = billRepository.findByIdForUpdate(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found"));
        PaymentTransaction tx = transactionRepository.findByPidx(pidx)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));

        reconcile(tx, bill);
        return paymentMapper.toStatusDto(bill, tx, false);
    }

    // ------------------------------------------------------------------ status

    @Transactional
    public KhaltiPaymentStatusResponseDto getStatusForStaff(UUID billId, UUID restaurantId) {
        return status(billId, restaurantId, true);
    }

    @Transactional
    public KhaltiPaymentStatusResponseDto getStatusForGuest(UUID restaurantId, String guestToken) {
        UUID billId = guestBillService.resolveBillId(restaurantId, guestToken);
        return status(billId, restaurantId, false);
    }

    private KhaltiPaymentStatusResponseDto status(UUID billId, UUID restaurantId, boolean forStaff) {
        Bill bill = lockBill(billId, restaurantId);

        Optional<PaymentTransaction> latest = transactionRepository.findFirstByBillIdOrderByInitiatedAtDesc(billId);
        if (latest.isEmpty()) {
            return paymentMapper.toNoAttemptStatusDto(bill);
        }
        PaymentTransaction tx = latest.get();
        reconcile(tx, bill); // covers "guest paid but closed the tab before returning"
        return paymentMapper.toStatusDto(bill, tx, forStaff);
    }

    // ------------------------------------------------------------------ cancel

    // Staff abandons a live link (e.g. before changing the discount). If the guest already paid, that wins.
    @Transactional
    public KhaltiPaymentStatusResponseDto cancelActiveAttempt(UUID billId, UUID restaurantId) {
        Bill bill = lockBill(billId, restaurantId);

        PaymentTransaction tx = transactionRepository
                .findByBillIdAndStatus(billId, PaymentTransactionStatus.INITIATED)
                .orElseThrow(() -> new InvalidOrderRequestException("There is no active Khalti payment on this bill"));

        reconcile(tx, bill);
        if (tx.getStatus() == PaymentTransactionStatus.INITIATED) {
            tx.setStatus(PaymentTransactionStatus.CANCELLED);
            transactionRepository.saveAndFlush(tx);
            log.info("Khalti attempt {} cancelled by staff (bill {})", tx.getId(), bill.getBillNumber());
        }
        return paymentMapper.toStatusDto(bill, tx, true);
    }

    // -------------------------------------------------------------- internals

    // Asks Khalti what really happened and updates our records. Safe to call repeatedly:
    // COMPLETED and REVIEW_REQUIRED attempts are final and never touched again.
    private void reconcile(PaymentTransaction tx, Bill bill) {
        if (tx.getStatus() == PaymentTransactionStatus.COMPLETED
                || tx.getStatus() == PaymentTransactionStatus.REVIEW_REQUIRED) {
            return;
        }

        KhaltiLookupApiResponse lookup = khaltiClient.lookup(tx.getPidx());
        String gatewayStatus = lookup.status();
        tx.setGatewayStatus(gatewayStatus);

        if (gatewayStatus == null) {
            log.warn("Khalti lookup for {} returned no status", tx.getPidx());
        } else {
            switch (gatewayStatus) {
                case "Completed" -> settleCompleted(tx, bill, lookup);
                case "Expired" -> {
                    if (tx.getStatus() == PaymentTransactionStatus.INITIATED) {
                        tx.setStatus(PaymentTransactionStatus.EXPIRED);
                    }
                }
                case "User canceled" -> {
                    if (tx.getStatus() == PaymentTransactionStatus.INITIATED) {
                        tx.setStatus(PaymentTransactionStatus.CANCELLED);
                    }
                }
                case "Refunded", "Partially Refunded" ->
                        flagForReview(tx, "Khalti reports this payment as " + gatewayStatus + ". Check the refund and the bill.");
                default -> { /* Pending / Initiated: keep waiting */ }
            }
        }
        // Flush now: Hibernate runs INSERTs before UPDATEs, and the "one active attempt per bill"
        // index would reject a new INITIATED row while this one still reads INITIATED in the database.
        transactionRepository.saveAndFlush(tx);
    }

    private void settleCompleted(PaymentTransaction tx, Bill bill, KhaltiLookupApiResponse lookup) {
        tx.setGatewayTransactionId(lookup.transactionId());
        Long paid = lookup.totalAmount();

        if (bill.getPaymentStatus() == PaymentStatus.PAID) {
            flagForReview(tx, "Khalti payment completed but the bill was already paid ("
                    + bill.getPaymentMethod() + "). Refund or reconcile.");
            return;
        }
        if (paid == null || !paid.equals(tx.getAmount()) || !paid.equals(bill.getTotal())) {
            flagForReview(tx, "Amount mismatch (paisa): Khalti received " + paid + ", link was "
                    + tx.getAmount() + ", bill total is " + bill.getTotal() + ".");
            return;
        }

        Instant now = Instant.now();
        tx.setStatus(PaymentTransactionStatus.COMPLETED);
        tx.setCompletedAt(now);

        bill.setPaymentMethod(PaymentMethod.KHALTI);
        bill.setPaidAmount(bill.getTotal());
        bill.setPaymentStatus(PaymentStatus.PAID);
        bill.setPaidAt(now);
        billRepository.save(bill);

        log.info("Bill {} paid via Khalti (attempt {}, transaction {})",
                bill.getBillNumber(), tx.getId(), lookup.transactionId());
    }

    private void flagForReview(PaymentTransaction tx, String note) {
        tx.setStatus(PaymentTransactionStatus.REVIEW_REQUIRED);
        tx.setReviewNote(note.length() > 255 ? note.substring(0, 255) : note);
        log.warn("Khalti attempt {} needs staff review: {}", tx.getId(), note);
    }

    private Bill lockBill(UUID billId, UUID restaurantId) {
        Bill bill = billRepository.findByIdForUpdate(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found"));
        if (!bill.getRestaurant().getId().equals(restaurantId)) {
            throw new InvalidOrderRequestException("Bill does not belong to this restaurant");
        }
        return bill;
    }

    private Instant computeExpiry(KhaltiInitiateApiResponse api) {
        if (api.expiresIn() != null) {
            return Instant.now().plusSeconds(api.expiresIn());
        }
        try {
            return api.expiresAt() != null ? OffsetDateTime.parse(api.expiresAt()).toInstant() : null;
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}