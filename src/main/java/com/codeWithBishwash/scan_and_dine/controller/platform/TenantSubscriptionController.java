package com.codeWithBishwash.scan_and_dine.controller.platform;

import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.subscription.AssignPlanRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.subscription.ExtendSubscriptionRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.subscription.TenantSubscriptionResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.auth.SuperAdmin;
import com.codeWithBishwash.scan_and_dine.service.platform.TenantSubscriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/tenants/{tenantId}/subscription")
@RequiredArgsConstructor
public class TenantSubscriptionController {

    private final TenantSubscriptionService tenantSubscriptionService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BILLING_ADMIN')")
    public ResponseEntity<ApiResponseDto<TenantSubscriptionResponseDto>> getActiveSubscription(
            @PathVariable UUID tenantId) {
        return ResponseEntity.ok(ApiResponseDto.success(
                "Subscription retrieved successfully", tenantSubscriptionService.getActiveSubscription(tenantId)));
    }

    @PatchMapping("/plan")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BILLING_ADMIN')")
    public ResponseEntity<ApiResponseDto<TenantSubscriptionResponseDto>> assignPlan(
            @PathVariable UUID tenantId,
            @Valid @RequestBody AssignPlanRequestDto dto,
            @AuthenticationPrincipal SuperAdmin admin) {
        return ResponseEntity.ok(ApiResponseDto.success(
                "Plan assigned successfully", tenantSubscriptionService.assignPlan(tenantId, dto, admin)));
    }

    @PatchMapping("/extend")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BILLING_ADMIN')")
    public ResponseEntity<ApiResponseDto<TenantSubscriptionResponseDto>> extendSubscription(
            @PathVariable UUID tenantId, @Valid @RequestBody ExtendSubscriptionRequestDto dto) {
        return ResponseEntity.ok(ApiResponseDto.success(
                "Subscription extended successfully", tenantSubscriptionService.extendSubscription(tenantId, dto)));
    }
}