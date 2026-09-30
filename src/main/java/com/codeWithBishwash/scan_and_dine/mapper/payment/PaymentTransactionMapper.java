package com.codeWithBishwash.scan_and_dine.mapper.payment;

import com.codeWithBishwash.scan_and_dine.dto.payment.KhaltiInitiateResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.payment.KhaltiPaymentStatusResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.bill.Bill;
import com.codeWithBishwash.scan_and_dine.entity.payment.PaymentTransaction;
import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentStatus;
import org.springframework.stereotype.Component;

@Component
public class PaymentTransactionMapper {

    public KhaltiInitiateResponseDto toInitiateResponseDto(Bill bill, PaymentTransaction tx, boolean reusedExistingLink) {
        return KhaltiInitiateResponseDto.builder()
                .billId(bill.getId())
                .billNumber(bill.getBillNumber())
                .transactionId(tx.getId())
                .pidx(tx.getPidx())
                .paymentUrl(tx.getPaymentUrl())
                .amount(tx.getAmount())
                .expiresAt(tx.getExpiresAt())
                .reusedExistingLink(reusedExistingLink)
                .billPaid(false)
                .build();
    }

    public KhaltiInitiateResponseDto toBillAlreadyPaidDto(Bill bill) {
        return KhaltiInitiateResponseDto.builder()
                .billId(bill.getId())
                .billNumber(bill.getBillNumber())
                .amount(bill.getTotal())
                .reusedExistingLink(false)
                .billPaid(true)
                .build();
    }

    public KhaltiPaymentStatusResponseDto toStatusDto(Bill bill, PaymentTransaction tx, boolean includeReviewNote) {
        return KhaltiPaymentStatusResponseDto.builder()
                .billId(bill.getId())
                .billNumber(bill.getBillNumber())
                .pidx(tx.getPidx())
                .attemptStatus(tx.getStatus())
                .gatewayStatus(tx.getGatewayStatus())
                .billPaymentStatus(bill.getPaymentStatus())
                .amount(tx.getAmount())
                .message(messageFor(tx))
                .reviewNote(includeReviewNote ? tx.getReviewNote() : null)
                .build();
    }

    public KhaltiPaymentStatusResponseDto toNoAttemptStatusDto(Bill bill) {
        return KhaltiPaymentStatusResponseDto.builder()
                .billId(bill.getId())
                .billNumber(bill.getBillNumber())
                .billPaymentStatus(bill.getPaymentStatus())
                .amount(bill.getTotal())
                .message(bill.getPaymentStatus() == PaymentStatus.PAID
                        ? "This bill has been paid. Thank you!"
                        : "No online payment has been started for this bill.")
                .build();
    }

    // Wording is safe to show to a guest.
    private String messageFor(PaymentTransaction tx) {
        return switch (tx.getStatus()) {
            case COMPLETED -> "Payment successful. Thank you!";
            case INITIATED -> "Pending".equals(tx.getGatewayStatus())
                    ? "Your payment is still being processed. Please wait a moment."
                    : "Waiting for payment.";
            case CANCELLED -> "The payment was cancelled. You can try again.";
            case EXPIRED -> "This payment link has expired. Please start a new payment.";
            case REVIEW_REQUIRED -> "We received your payment but a staff member needs to confirm it. Please show this screen to staff.";
        };
    }
}