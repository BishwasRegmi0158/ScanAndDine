package com.codeWithBishwash.scan_and_dine.dto.restaurant;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.ThermalPaperSize;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalTime;


@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRestaurantSettingsRequestDto {

    @Size(max = 20)
    private String panVatNumber;

    @DecimalMin("0.00")
    @DecimalMax("100.00")
    private BigDecimal serviceChargeRate; // percentage: 10.00 = 10%

    @Size(min = 3, max = 3)
    private String currencyCode;

    private Boolean isIrdApproved;

    private ThermalPaperSize thermalPaperSize;

    private LocalTime openTime;

    private LocalTime closeTime;
}