package com.codeWithBishwash.scan_and_dine.dto.bill;

import com.codeWithBishwash.scan_and_dine.enums.payment.DiscountType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplyDiscountRequestDto {

    @NotNull
    private DiscountType discountType; // FLAT_AMOUNT or PERCENTAGE

    @NotNull
    @Positive
    private Long discountValue;

    @NotBlank
    private String discountReason;
}