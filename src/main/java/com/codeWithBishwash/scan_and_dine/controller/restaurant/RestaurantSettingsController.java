package com.codeWithBishwash.scan_and_dine.controller.restaurant;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.restaurant.RestaurantSettingsResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.restaurant.UpdateRestaurantLocationRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.restaurant.UpdateRestaurantSettingsRequestDto;
import com.codeWithBishwash.scan_and_dine.service.restaurant.RestaurantSettingsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
@Tag(name = "02 Restaurant Setup")
@RestController
@RequestMapping("/api/restaurant-settings")
@RequiredArgsConstructor
public class RestaurantSettingsController {

    private final RestaurantSettingsService restaurantSettingsService;

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @GetMapping
    public ResponseEntity<ApiResponseDto<RestaurantSettingsResponseDto>> getSettings(
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        RestaurantSettingsResponseDto settings = restaurantSettingsService.getSettings(currentUser.getRestaurantId());
        return ResponseEntity.ok(ApiResponseDto.success("Settings fetched successfully", settings));
    }

    // Service charge, hours, currency, paper size, PAN/VAT — OWNER or MANAGER.
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @PatchMapping
    public ResponseEntity<ApiResponseDto<RestaurantSettingsResponseDto>> updateSettings(
            @Valid @RequestBody UpdateRestaurantSettingsRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        RestaurantSettingsResponseDto settings =
                restaurantSettingsService.updateSettings(currentUser.getRestaurantId(), dto);
        return ResponseEntity.ok(ApiResponseDto.success("Settings updated successfully", settings));
    }

    // Pin location + geofence radius — OWNER only.
    @PreAuthorize("hasRole('OWNER')")
    @PatchMapping("/location")
    public ResponseEntity<ApiResponseDto<RestaurantSettingsResponseDto>> updateLocation(
            @Valid @RequestBody UpdateRestaurantLocationRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        RestaurantSettingsResponseDto settings =
                restaurantSettingsService.updateLocation(currentUser.getRestaurantId(), dto);
        return ResponseEntity.ok(ApiResponseDto.success("Location updated successfully", settings));
    }
}