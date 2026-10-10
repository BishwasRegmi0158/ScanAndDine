package com.codeWithBishwash.scan_and_dine.controller.guest;

import com.codeWithBishwash.scan_and_dine.dto.TableService.ServiceRequestCreateDto;
import com.codeWithBishwash.scan_and_dine.dto.TableService.ServiceRequestResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.service.restaurant.TableServiceRequestService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
@Tag(name = "05 Guest Experience")
@RestController
@RequestMapping("/api/public/restaurants/{restaurantId}")
@RequiredArgsConstructor
public class PublicServiceRequestController {

    private final TableServiceRequestService serviceRequestService;

    // Guest taps "Call Waiter" / "Water" / "Bill" / etc. — no auth, tableId comes from the QR-resolved
    @PostMapping("/service-requests")
    public ResponseEntity<ApiResponseDto<ServiceRequestResponseDto>> createRequest(
            @PathVariable UUID restaurantId,
            @RequestBody ServiceRequestCreateDto dto) {

        ServiceRequestResponseDto response = serviceRequestService.createRequest(restaurantId, dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Request sent successfully", response));
    }
}