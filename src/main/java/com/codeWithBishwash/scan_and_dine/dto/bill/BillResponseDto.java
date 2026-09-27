package com.codeWithBishwash.scan_and_dine.dto.bill;

import com.codeWithBishwash.scan_and_dine.enums.payment.BillingStatus;
import com.codeWithBishwash.scan_and_dine.enums.payment.DiscountType;
import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentMethod;
import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentStatus;
import lombok.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillResponseDto {

    private UUID id;
    private String billNumber;
    private UUID orderId;
    private String orderRef;

    private Long subtotal;
    private Long serviceChargeAmount;
    private Long vatAmount;
    private DiscountType discountType;
    private Long discountValue;
    private Long discountAmount;
    private String discountReason;
    private Long total;
    private Long paidAmount;
    private Long remainingAmount; // total - paidAmount, computed in the mapper
    private Long changeDue; // only set right after a cash payment; not a Bill column

    private PaymentMethod paymentMethod;
    private BillingStatus status;
    private PaymentStatus paymentStatus;

    private UUID regularCustomerId;
    private String regularCustomerName;

    private List<BillItemResponseDto> items; // what was actually billed — always sums to subtotal
    private List<VoidedItemResponseDto> voidedItems; // cancelled items, staff visibility only

    private Instant generatedAt;
    private Instant paidAt;
}