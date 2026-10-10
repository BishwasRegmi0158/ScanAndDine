package com.codeWithBishwash.scan_and_dine.controller.restaurant;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.floor.CreateFloorRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.floor.FloorResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.floor.UpdateFloorRequestDto;
import com.codeWithBishwash.scan_and_dine.service.restaurant.FloorService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
@Tag(name = "02 Restaurant Setup")
@RestController
@RequestMapping("/api/floors")
@RequiredArgsConstructor
public class FloorController {

    private final FloorService floorService;

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @PostMapping
    public ResponseEntity<ApiResponseDto<FloorResponseDto>> createFloor(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody CreateFloorRequestDto request) {

        FloorResponseDto response = floorService.createFloor(userDetails.getRestaurantId(), request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Floor created successfully", response));
    }

    // Any authenticated staff can list floors (needed to pick a floor when creating a table).
    @GetMapping
    public ResponseEntity<ApiResponseDto<List<FloorResponseDto>>> getFloors(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "false") boolean includeInactive) {

        List<FloorResponseDto> response = floorService.getFloors(userDetails.getRestaurantId(), includeInactive);

        return ResponseEntity.ok(ApiResponseDto.success("Floors fetched successfully", response));
    }

    @GetMapping("/{floorId}")
    public ResponseEntity<ApiResponseDto<FloorResponseDto>> getFloor(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID floorId) {

        FloorResponseDto response = floorService.getFloor(userDetails.getRestaurantId(), floorId);

        return ResponseEntity.ok(ApiResponseDto.success("Floor fetched successfully", response));
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @PatchMapping("/{floorId}")
    public ResponseEntity<ApiResponseDto<FloorResponseDto>> updateFloor(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID floorId,
            @Valid @RequestBody UpdateFloorRequestDto request) {

        FloorResponseDto response = floorService.updateFloor(userDetails.getRestaurantId(), floorId, request);

        return ResponseEntity.ok(ApiResponseDto.success("Floor updated successfully", response));
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @DeleteMapping("/{floorId}")
    public ResponseEntity<ApiResponseDto<Void>> deactivateFloor(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID floorId) {

        floorService.deactivateFloor(userDetails.getRestaurantId(), floorId);

        return ResponseEntity.ok(ApiResponseDto.success("Floor deactivated successfully", null));
    }
}