package com.codeWithBishwash.scan_and_dine.controller.credit;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.credit.RegisterRegularCustomerRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.credit.RegularCustomerResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.credit.SettleCreditRequestDto;
import com.codeWithBishwash.scan_and_dine.service.credit.RegularCustomerService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
@Tag(name = "07 Billing and Payments")
@RestController
@RequestMapping("/api/regular-customers")
@RequiredArgsConstructor
public class RegularCustomerController {

    private final RegularCustomerService regularCustomerService;

    @PreAuthorize("hasAnyRole('OWNER','MANAGER','WAITER','FINANCE')")
    @PostMapping
    public ResponseEntity<ApiResponseDto<RegularCustomerResponseDto>> register(
            @Valid @RequestBody RegisterRegularCustomerRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        RegularCustomerResponseDto customer = regularCustomerService.register(dto, currentUser.getRestaurantId());
        return ResponseEntity.ok(ApiResponseDto.success("Customer registered successfully", customer));
    }

    // Staff's counter lookup — search by phone to find the profile and see the balance at a glance.
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','WAITER','FINANCE')")
    @GetMapping("/lookup")
    public ResponseEntity<ApiResponseDto<RegularCustomerResponseDto>> findByPhone(
            @RequestParam String phone,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        RegularCustomerResponseDto customer = regularCustomerService.findByPhone(currentUser.getRestaurantId(), phone);
        return ResponseEntity.ok(ApiResponseDto.success("Customer fetched successfully", customer));
    }

    // Partial or full settlement against the customer's running balance — not tied to one bill.
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','WAITER','FINANCE')")
    @PostMapping("/{customerId}/settle")
    public ResponseEntity<ApiResponseDto<RegularCustomerResponseDto>> settleCredit(
            @PathVariable UUID customerId,
            @Valid @RequestBody SettleCreditRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        RegularCustomerResponseDto customer = regularCustomerService.settleCredit(
                customerId, dto, currentUser.getStaffId());
        return ResponseEntity.ok(ApiResponseDto.success("Credit settled successfully", customer));
    }
}