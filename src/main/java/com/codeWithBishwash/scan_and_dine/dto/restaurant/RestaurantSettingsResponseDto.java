package com.codeWithBishwash.scan_and_dine.dto.restaurant;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.ThermalPaperSize;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RestaurantSettingsResponseDto {
    private String panVatNumber;
    private BigDecimal serviceChargeRate;
    private String currencyCode;
    private Boolean isIrdApproved;
    private ThermalPaperSize thermalPaperSize;
    private Double latitude;
    private Double longitude;
    private Integer geofenceRadiusMeters;
    private LocalTime openTime;
    private LocalTime closeTime;
}