package com.codeWithBishwash.scan_and_dine.controller.platform;

import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.feature.TenantFeatureGrantResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.feature.ToggleFeatureGrantRequestDto;
import com.codeWithBishwash.scan_and_dine.entity.auth.SuperAdmin;
import com.codeWithBishwash.scan_and_dine.service.platform.TenantFeatureGrantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/tenants/{tenantId}/features")
@RequiredArgsConstructor
public class TenantFeatureGrantController {

    private final TenantFeatureGrantService tenantFeatureGrantService;

    @PatchMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDto<TenantFeatureGrantResponseDto>> toggleFeature(
            @PathVariable UUID tenantId,
            @Valid @RequestBody ToggleFeatureGrantRequestDto dto,
            @AuthenticationPrincipal SuperAdmin admin) {
        return ResponseEntity.ok(ApiResponseDto.success(
                "Feature grant updated successfully", tenantFeatureGrantService.toggleFeature(tenantId, dto, admin)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BILLING_ADMIN', 'SUPPORT_AGENT')")
    public ResponseEntity<ApiResponseDto<List<TenantFeatureGrantResponseDto>>> listGrants(
            @PathVariable UUID tenantId) {
        return ResponseEntity.ok(ApiResponseDto.success(
                "Feature grants retrieved successfully", tenantFeatureGrantService.listGrantsForTenant(tenantId)));
    }
}