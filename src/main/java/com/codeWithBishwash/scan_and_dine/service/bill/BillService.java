package com.codeWithBishwash.scan_and_dine.service.bill;

import com.codeWithBishwash.scan_and_dine.dto.bill.ApplyDiscountRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.bill.BillResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.bill.CashPaymentRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.bill.CreateBillRequestDto;
import com.codeWithBishwash.scan_and_dine.entity.bill.Bill;
import com.codeWithBishwash.scan_and_dine.entity.bill.BillItem;
import com.codeWithBishwash.scan_and_dine.entity.bill.BillNumberCounter;
import com.codeWithBishwash.scan_and_dine.entity.credit.RegularCustomer;
import com.codeWithBishwash.scan_and_dine.entity.order.Order;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantSettings;
import com.codeWithBishwash.scan_and_dine.enums.order.KitchenStatus;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus;
import com.codeWithBishwash.scan_and_dine.enums.payment.BillingStatus;
import com.codeWithBishwash.scan_and_dine.enums.payment.DiscountType;
import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentMethod;
import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentStatus;
import com.codeWithBishwash.scan_and_dine.exception.InvalidOrderRequestException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.bill.BillMapper;
import com.codeWithBishwash.scan_and_dine.repository.bill.BillNumberCounterRepository;
import com.codeWithBishwash.scan_and_dine.repository.bill.BillRepository;
import com.codeWithBishwash.scan_and_dine.repository.order.OrderRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantSettingsRepository;
import com.codeWithBishwash.scan_and_dine.service.credit.RegularCustomerService;
import com.codeWithBishwash.scan_and_dine.service.document.ReferenceGeneratorService;
import com.codeWithBishwash.scan_and_dine.service.order.OrderService;
import com.codeWithBishwash.scan_and_dine.utils.SequentialNumberGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BillService {

    private final BillRepository billRepository;
    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;
    private final RestaurantSettingsRepository restaurantSettingsRepository;
    private final BillMapper billMapper;
    private final RegularCustomerService regularCustomerService;
    private final SequentialNumberGenerator sequentialNumberGenerator;
    private final BillNumberCounterRepository billNumberCounterRepository;
    private final ReferenceGeneratorService referenceGeneratorService;
    private final OrderService orderService;

    // 13% VAT — same rate used elsewhere in the system for order-level tax display
    private static final double VAT_RATE = 0.13;

    // Generating a bill also completes the order in the same transaction, so a GENERATED bill
    // only ever exists on a COMPLETED order. Billing is only allowed once the food is READY.
    @Transactional
    public BillResponseDto generateBill(CreateBillRequestDto dto, UUID restaurantId, UUID staffId) {
        Order order = orderRepository.findByIdForUpdate(dto.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (!order.getRestaurant().getId().equals(restaurantId)) {
            throw new InvalidOrderRequestException("Order does not belong to this restaurant");
        }
        if (order.getBillingStatus() == BillingStatus.GENERATED) {
            throw new InvalidOrderRequestException("This order has already been billed");
        }
        if (order.getStatus() != OrderStatus.READY) {
            log.warn("Bill rejected for order {}: order is {}, not READY", order.getId(), order.getStatus());
            throw new InvalidOrderRequestException(
                    "A bill can only be generated once the food is ready. This order is " + order.getStatus());
        }
        boolean hasUnfinishedItems = order.getItems().stream()
                .anyMatch(i -> i.getKitchenStatus() == KitchenStatus.QUEUED
                        || i.getKitchenStatus() == KitchenStatus.PREPARING);
        if (hasUnfinishedItems) {
            log.warn("Bill rejected for order {}: some items are not ready yet", order.getId());
            throw new InvalidOrderRequestException(
                    "Some items are not ready yet. Wait for the kitchen, or cancel them, before billing");
        }
        if (dto.getPaymentMethod() == PaymentMethod.CREDIT && dto.getRegularCustomerId() == null) {
            throw new InvalidOrderRequestException("regularCustomerId is required when paymentMethod is CREDIT");
        }

        RestaurantSettings settings = restaurantSettingsRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant settings not found"));

        // Only completed (non-cancelled) items count toward any total.
        long subtotal = order.getItems().stream()
                .filter(item -> item.getKitchenStatus() != KitchenStatus.CANCELLED)
                .mapToLong(OrderItem::getPrice)
                .sum();

        long discountAmount = resolveDiscountAmount(dto.getDiscountType(), dto.getDiscountValue(), subtotal);
        if (discountAmount > 0 && (dto.getDiscountReason() == null || dto.getDiscountReason().isBlank())) {
            throw new InvalidOrderRequestException("discountReason is required when a discount is applied");
        }

        long serviceChargeAmount = Math.round(subtotal * settings.getServiceChargeRate().doubleValue() / 100.0);
        long taxableBase = subtotal - discountAmount + serviceChargeAmount;
        long vatAmount = Math.round(taxableBase * VAT_RATE);
        long grandTotal = taxableBase + vatAmount;

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        Bill bill = Bill.builder()
                .restaurant(restaurant)
                .order(order)
                .billNumber(generateBillNumber(restaurantId))
                .subtotal(subtotal)
                .serviceChargeAmount(serviceChargeAmount)
                .vatAmount(vatAmount)
                .discountType(dto.getDiscountType())
                .discountValue(dto.getDiscountValue())
                .discountAmount(discountAmount)
                .discountReason(dto.getDiscountReason())
                .discountAppliedByStaffId(discountAmount > 0 ? staffId : null)
                .total(grandTotal)
                .paymentMethod(dto.getPaymentMethod())
                .status(BillingStatus.GENERATED)
                .paymentStatus(PaymentStatus.UNPAID)
                .generatedByStaffId(staffId)
                .generatedAt(Instant.now())
                .build();

        bill.getItems().addAll(snapshotItems(order, bill));

        Bill saved = billRepository.save(bill);

        order.setBillingStatus(BillingStatus.GENERATED);
        orderRepository.save(order);

        // The bill exists, so the order is now finished: READY -> COMPLETED, table released.
        // Same transaction: if this fails, the bill above is rolled back too.
        orderService.completeOrderAfterBilling(order, staffId.toString());

        log.info("Bill {} generated for order {} (restaurant {}): total={}, method={}, by staff {}",
                saved.getBillNumber(), order.getId(), restaurantId, grandTotal, dto.getPaymentMethod(), staffId);

        // Credit resolves something at generation time — it pushes the frozen total onto
        if (dto.getPaymentMethod() == PaymentMethod.CREDIT) {
            RegularCustomer customer = regularCustomerService.chargeCredit(
                    dto.getRegularCustomerId(), restaurantId, grandTotal, saved, staffId);
            saved.setRegularCustomer(customer);
            saved = billRepository.save(saved);
        }

        return billMapper.toResponseDto(saved);
    }

    // Staff adjusting/adding a discount before the bill is paid. Discount, service charge
    @Transactional
    public BillResponseDto applyDiscount(UUID billId, ApplyDiscountRequestDto dto, UUID staffId) {
        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found"));

        if (bill.getPaymentStatus() == PaymentStatus.PAID) {
            throw new InvalidOrderRequestException("Cannot change the discount on a bill that has already been paid");
        }

        long discountAmount = resolveDiscountAmount(dto.getDiscountType(), dto.getDiscountValue(), bill.getSubtotal());
        if (discountAmount > 0 && (dto.getDiscountReason() == null || dto.getDiscountReason().isBlank())) {
            throw new InvalidOrderRequestException("discountReason is required when a discount is applied");
        }

        long taxableBase = bill.getSubtotal() - discountAmount + bill.getServiceChargeAmount();
        long vatAmount = Math.round(taxableBase * VAT_RATE);
        long grandTotal = taxableBase + vatAmount;

        bill.setDiscountType(dto.getDiscountType());
        bill.setDiscountValue(dto.getDiscountValue());
        bill.setDiscountAmount(discountAmount);
        bill.setDiscountReason(dto.getDiscountReason());
        bill.setDiscountAppliedByStaffId(staffId);
        bill.setVatAmount(vatAmount);
        bill.setTotal(grandTotal);

        return billMapper.toResponseDto(billRepository.save(bill));
    }

    // The 800/1000 scenario: validates the tendered amount, marks the bill paid for exactly
    @Transactional
    public BillResponseDto payCash(UUID billId, CashPaymentRequestDto dto, UUID staffId) {
        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found"));

        if (bill.getPaymentStatus() == PaymentStatus.PAID) {
            throw new InvalidOrderRequestException("Bill is already paid");
        }
        if (dto.getAmountTendered() < bill.getTotal()) {
            throw new InvalidOrderRequestException("Amount tendered is less than the bill total");
        }

        long changeDue = dto.getAmountTendered() - bill.getTotal();

        bill.setPaymentMethod(PaymentMethod.CASH);
        bill.setPaidAmount(bill.getTotal());
        bill.setPaymentStatus(PaymentStatus.PAID);
        bill.setPaidAt(Instant.now());

        Bill saved = billRepository.save(bill);
        return billMapper.toResponseDto(saved, changeDue);
    }

    // FLAT_AMOUNT is used as-is (minor units). PERCENTAGE is stored as value/100 = percent
    private long resolveDiscountAmount(DiscountType type, Long value, long baseAmount) {
        if (type == null || value == null) {
            return 0L;
        }
        long amount = switch (type) {
            case FLAT_AMOUNT -> value;
            case PERCENTAGE -> Math.round(baseAmount * value / 10000.0);
        };
        if (amount > baseAmount) {
            throw new InvalidOrderRequestException("Discount cannot exceed the bill amount");
        }
        return amount;
    }

    // Freezes only the completed order lines as BillItem rows — cancelled items are
    // deliberately excluded here
    private List<BillItem> snapshotItems(Order order, Bill bill) {
        return order.getItems().stream()
                .filter(item -> item.getKitchenStatus() != KitchenStatus.CANCELLED)
                .map(item -> BillItem.builder()
                        .bill(bill)
                        .menuItemId(item.getMenuItem() != null ? item.getMenuItem().getId() : null)
                        .kotItemKey(item.getKotItemKey())
                        .itemName(item.getName())
                        .variantName(item.getVariantName())
                        .qty(item.getQty())
                        .unitPrice(item.getQty() != null && item.getQty() > 0
                                ? item.getPrice() / item.getQty() : item.getPrice())
                        .lineTotal(item.getPrice())
                        .build())
                .collect(Collectors.toList());
    }

    // Concurrency-safe yearly sequential bill number (e.g. "BILL-2026-0001")
    private String generateBillNumber(UUID restaurantId) {
        int currentYear = referenceGeneratorService.today().getYear();

        billNumberCounterRepository.ensureCounterExists(UUID.randomUUID(), restaurantId, currentYear);

        BillNumberCounter counter = billNumberCounterRepository
                .findForUpdate(restaurantId, currentYear)
                .orElseThrow(() -> new IllegalStateException("Bill counter row missing after ensureCounterExists"));

        String billNumber = sequentialNumberGenerator.generate("BILL", currentYear, counter.getCountSoFar());

        counter.setCountSoFar(counter.getCountSoFar() + 1);
        billNumberCounterRepository.save(counter);

        return billNumber;
    }
}