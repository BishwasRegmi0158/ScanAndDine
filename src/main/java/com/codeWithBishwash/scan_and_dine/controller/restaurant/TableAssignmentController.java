package com.codeWithBishwash.scan_and_dine.controller.restaurant;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.table.AssignTableRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.table.AssignZoneRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.table.TableAssignmentResponseDto;
import com.codeWithBishwash.scan_and_dine.service.restaurant.TableAssignmentService;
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
@RequestMapping("/api/table-assignments")
@RequiredArgsConstructor
public class TableAssignmentController {

    private final TableAssignmentService tableAssignmentService;

    @PostMapping("/tables/{tableId}/assign")
    public ResponseEntity<ApiResponseDto<TableAssignmentResponseDto>> assignTable(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID tableId,
            @Valid @RequestBody AssignTableRequestDto request) {

        TableAssignmentResponseDto response = tableAssignmentService
                .assignTable(userDetails.getRestaurantId(), tableId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Table assigned successfully", response));
    }

    @PostMapping("/zones/assign")
    public ResponseEntity<ApiResponseDto<List<TableAssignmentResponseDto>>> assignZone(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody AssignZoneRequestDto request) {

        List<TableAssignmentResponseDto> response = tableAssignmentService
                .assignZone(userDetails.getRestaurantId(), request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Zone assigned successfully", response));
    }

    @PostMapping("/staff/{staffId}/end-shift")
    public ResponseEntity<ApiResponseDto<Void>> endShift(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID staffId) {

        tableAssignmentService.endShift(userDetails.getRestaurantId(), staffId);

        return ResponseEntity.ok(ApiResponseDto.success("Shift ended successfully", null));
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponseDto<List<TableAssignmentResponseDto>>> getActiveAssignments(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        List<TableAssignmentResponseDto> response = tableAssignmentService
                .getActiveAssignments(userDetails.getRestaurantId());

        return ResponseEntity.ok(ApiResponseDto.success("Active assignments fetched successfully", response));
    }
}