package com.codeWithBishwash.scan_and_dine.dto.bill;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CashPaymentRequestDto {

    @NotNull
    @Positive
    private Long amountTendered;
}