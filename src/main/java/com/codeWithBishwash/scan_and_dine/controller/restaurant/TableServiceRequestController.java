package com.codeWithBishwash.scan_and_dine.controller.restaurant;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.TableService.ServiceRequestResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.TableService.ServiceRequestUpdateStatusDto;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.service.restaurant.TableServiceRequestService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
@Tag(name = "05 Guest Experience")
@RestController
@RequestMapping("/api/service-requests")
@RequiredArgsConstructor
public class TableServiceRequestController {

    private final TableServiceRequestService serviceRequestService;

    // Staff dashboard: the live pending queue.
    @GetMapping
    public ResponseEntity<ApiResponseDto<List<ServiceRequestResponseDto>>> listPending(
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        List<ServiceRequestResponseDto> response =
                serviceRequestService.listPending(currentUser.getRestaurantId());

        return ResponseEntity.ok(ApiResponseDto.success("Pending requests fetched successfully", response));
    }

    // Staff: full request history for one table.
    @GetMapping("/table/{tableId}")
    public ResponseEntity<ApiResponseDto<List<ServiceRequestResponseDto>>> listForTable(
            @PathVariable UUID tableId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        List<ServiceRequestResponseDto> response =
                serviceRequestService.listForTable(currentUser.getRestaurantId(), tableId);

        return ResponseEntity.ok(ApiResponseDto.success("Table requests fetched successfully", response));
    }

    // Staff: acknowledge or resolve a request.
    @PatchMapping("/{requestId}/status")
    public ResponseEntity<ApiResponseDto<ServiceRequestResponseDto>> updateStatus(
            @PathVariable UUID requestId,
            @RequestBody ServiceRequestUpdateStatusDto dto,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        ServiceRequestResponseDto response = serviceRequestService.updateStatus(
                currentUser.getRestaurantId(), requestId, dto, currentUser.getStaffId());

        return ResponseEntity.ok(ApiResponseDto.success("Request status updated successfully", response));
    }
}