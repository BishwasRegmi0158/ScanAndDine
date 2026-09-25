package com.codeWithBishwash.scan_and_dine.dto.bill;


import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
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

    @PositiveOrZero
    private Long discountAmount; // optional, minor units

    private String discountReason; // required in service layer if discountAmount > 0

    private PaymentMethod paymentMethod; // can also be set later via a separate settle/pay endpoint

    private UUID regularCustomerId; // required when paymentMethod == CREDIT
}