package com.codeWithBishwash.scan_and_dine.mapper.restaurant;

import com.codeWithBishwash.scan_and_dine.dto.restaurant.RestaurantSettingsResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantSettings;
import org.springframework.stereotype.Component;

@Component
public class RestaurantSettingsMapper {

    public RestaurantSettingsResponseDto toResponseDto(RestaurantSettings settings) {
        return RestaurantSettingsResponseDto.builder()
                .panVatNumber(settings.getPanVatNumber())
                .serviceChargeRate(settings.getServiceChargeRate())
                .currencyCode(settings.getCurrencyCode())
                .isIrdApproved(settings.getIsIrdApproved())
                .thermalPaperSize(settings.getThermalPaperSize())
                .latitude(settings.getLatitude())
                .longitude(settings.getLongitude())
                .geofenceRadiusMeters(settings.getGeofenceRadiusMeters())
                .openTime(settings.getOpenTime())
                .closeTime(settings.getCloseTime())
                .build();
    }
}