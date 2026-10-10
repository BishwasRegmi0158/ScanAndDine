package com.codeWithBishwash.scan_and_dine.controller.restaurant;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.table.CreateTableRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.table.TableResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.table.UpdateTableRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.table.UpdateTableStatusRequestDto;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableZone;
import com.codeWithBishwash.scan_and_dine.service.restaurant.RestaurantTableService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
@Tag(name = "02 Restaurant Setup")
@RestController
@RequestMapping("/api/tables")
@RequiredArgsConstructor
public class RestaurantTableController {

    private final RestaurantTableService restaurantTableService;

    @PostMapping
    public ResponseEntity<ApiResponseDto<TableResponseDto>> createTable(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody CreateTableRequestDto request) {

        TableResponseDto response = restaurantTableService.createTable(userDetails.getRestaurantId(), request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Table created successfully", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponseDto<List<TableResponseDto>>> getTables(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) TableZone zone) {

        List<TableResponseDto> response = restaurantTableService.getTables(userDetails.getRestaurantId(), zone);

        return ResponseEntity.ok(ApiResponseDto.success("Tables fetched successfully", response));
    }

    @GetMapping("/{tableId}")
    public ResponseEntity<ApiResponseDto<TableResponseDto>> getTable(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID tableId) {

        TableResponseDto response = restaurantTableService.getTable(userDetails.getRestaurantId(), tableId);

        return ResponseEntity.ok(ApiResponseDto.success("Table fetched successfully", response));
    }

    @PutMapping("/{tableId}")
    public ResponseEntity<ApiResponseDto<TableResponseDto>> updateTable(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID tableId,
            @Valid @RequestBody UpdateTableRequestDto request) {

        TableResponseDto response = restaurantTableService.updateTable(userDetails.getRestaurantId(), tableId, request);

        return ResponseEntity.ok(ApiResponseDto.success("Table updated successfully", response));
    }

    @PatchMapping("/{tableId}/status")
    public ResponseEntity<ApiResponseDto<TableResponseDto>> updateTableStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID tableId,
            @Valid @RequestBody UpdateTableStatusRequestDto request) {

        TableResponseDto response = restaurantTableService.updateTableStatus(userDetails.getRestaurantId(), tableId, request);

        return ResponseEntity.ok(ApiResponseDto.success("Table status updated successfully", response));
    }

    @DeleteMapping("/{tableId}")
    public ResponseEntity<ApiResponseDto<Void>> deleteTable(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID tableId) {

        restaurantTableService.deleteTable(userDetails.getRestaurantId(), tableId);

        return ResponseEntity.ok(ApiResponseDto.success("Table deleted successfully", null));
    }

    @PostMapping("/{tableId}/regenerate-qr")
    public ResponseEntity<ApiResponseDto<TableResponseDto>> regenerateQrToken(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID tableId) {

        TableResponseDto response = restaurantTableService
                .regenerateQrToken(userDetails.getRestaurantId(), tableId);

        return ResponseEntity.ok(ApiResponseDto.success("QR code regenerated successfully", response));
    }
}