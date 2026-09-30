package com.codeWithBishwash.scan_and_dine.dto.bill;

import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentStatus;
import lombok.*;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GuestBillResponseDto {

    private String billNumber;
    private String orderRef;
    private List<BillItemResponseDto> items;
    private Long subtotal;
    private Long serviceChargeAmount;
    private Long discountAmount;
    private Long vatAmount;
    private Long total;
    private Long paidAmount;
    private PaymentStatus paymentStatus;
    private Instant generatedAt;
    private Instant paidAt;
}