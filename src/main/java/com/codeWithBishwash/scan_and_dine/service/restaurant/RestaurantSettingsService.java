package com.codeWithBishwash.scan_and_dine.service.restaurant;

import com.codeWithBishwash.scan_and_dine.dto.restaurant.RestaurantSettingsResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.restaurant.UpdateRestaurantLocationRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.restaurant.UpdateRestaurantSettingsRequestDto;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantSettings;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.restaurant.RestaurantSettingsMapper;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RestaurantSettingsService {

    private final RestaurantSettingsRepository restaurantSettingsRepository;
    private final RestaurantSettingsMapper restaurantSettingsMapper;

    public RestaurantSettingsResponseDto getSettings(UUID restaurantId) {
        return restaurantSettingsMapper.toResponseDto(findSettings(restaurantId));
    }

    @Transactional
    public RestaurantSettingsResponseDto updateSettings(UUID restaurantId, UpdateRestaurantSettingsRequestDto dto) {
        RestaurantSettings settings = findSettings(restaurantId);

        if (dto.getPanVatNumber() != null) settings.setPanVatNumber(dto.getPanVatNumber());
        if (dto.getServiceChargeRate() != null) settings.setServiceChargeRate(dto.getServiceChargeRate());
        if (dto.getCurrencyCode() != null) settings.setCurrencyCode(dto.getCurrencyCode());
        if (dto.getIsIrdApproved() != null) settings.setIsIrdApproved(dto.getIsIrdApproved());
        if (dto.getThermalPaperSize() != null) settings.setThermalPaperSize(dto.getThermalPaperSize());
        if (dto.getOpenTime() != null) settings.setOpenTime(dto.getOpenTime());
        if (dto.getCloseTime() != null) settings.setCloseTime(dto.getCloseTime());

        return restaurantSettingsMapper.toResponseDto(restaurantSettingsRepository.save(settings));
    }

    @Transactional
    public RestaurantSettingsResponseDto updateLocation(UUID restaurantId, UpdateRestaurantLocationRequestDto dto) {
        RestaurantSettings settings = findSettings(restaurantId);

        settings.setLatitude(dto.getLatitude());
        settings.setLongitude(dto.getLongitude());
        if (dto.getGeofenceRadiusMeters() != null) {
            settings.setGeofenceRadiusMeters(dto.getGeofenceRadiusMeters());
        }

        return restaurantSettingsMapper.toResponseDto(restaurantSettingsRepository.save(settings));
    }

    private RestaurantSettings findSettings(UUID restaurantId) {
        return restaurantSettingsRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant settings not found"));
    }
}