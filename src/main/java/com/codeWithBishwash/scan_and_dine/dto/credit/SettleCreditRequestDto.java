package com.codeWithBishwash.scan_and_dine.dto.credit;

import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettleCreditRequestDto {

    @NotNull
    @Positive
    private Long amountPaid; // may be less than the full outstanding balance — partial settlement allowed

    private PaymentMethod paymentMethod; // CASH or ESEWA — how they're paying off the credit today
}