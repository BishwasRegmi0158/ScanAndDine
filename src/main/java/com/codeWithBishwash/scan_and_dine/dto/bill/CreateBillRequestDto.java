package com.codeWithBishwash.scan_and_dine.dto.bill;

import com.codeWithBishwash.scan_and_dine.enums.payment.DiscountType;
import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateBillRequestDto {

    @NotNull
    private UUID orderId;

    private DiscountType discountType; // FLAT_AMOUNT or PERCENTAGE — null means no discount

    @Positive
    private Long discountValue;

    private String discountReason; // required in service layer if discountType/discountValue set

    private PaymentMethod paymentMethod; // can also be set later via a separate settle/pay endpoint

    private UUID regularCustomerId; // required when paymentMethod == CREDIT
}