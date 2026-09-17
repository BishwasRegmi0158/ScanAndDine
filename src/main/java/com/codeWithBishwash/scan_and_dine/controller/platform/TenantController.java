package com.codeWithBishwash.scan_and_dine.controller.platform;

import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.tenant.CreateTenantRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.tenant.TenantResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.auth.SuperAdmin;
import com.codeWithBishwash.scan_and_dine.service.platform.TenantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDto<TenantResponseDto>> createTenant(
            @Valid @RequestBody CreateTenantRequestDto dto) {
        TenantResponseDto response = tenantService.createTenant(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Tenant created successfully", response));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BILLING_ADMIN', 'SUPPORT_AGENT')")
    public ResponseEntity<ApiResponseDto<List<TenantResponseDto>>> listTenants() {
        return ResponseEntity.ok(ApiResponseDto.success("Tenants retrieved successfully", tenantService.listTenants()));
    }

    @GetMapping("/{tenantId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BILLING_ADMIN', 'SUPPORT_AGENT')")
    public ResponseEntity<ApiResponseDto<TenantResponseDto>> getTenant(@PathVariable UUID tenantId) {
        return ResponseEntity.ok(ApiResponseDto.success("Tenant retrieved successfully", tenantService.getTenant(tenantId)));
    }

    @PatchMapping("/{tenantId}/suspend")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDto<Void>> suspendTenant(
            @PathVariable UUID tenantId, @AuthenticationPrincipal SuperAdmin admin) {
        tenantService.suspendTenant(tenantId, admin);
        return ResponseEntity.ok(ApiResponseDto.success("Tenant suspended successfully", null));
    }

    @PatchMapping("/{tenantId}/reactivate")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDto<Void>> reactivateTenant(
            @PathVariable UUID tenantId, @AuthenticationPrincipal SuperAdmin admin) {
        tenantService.reactivateTenant(tenantId, admin);
        return ResponseEntity.ok(ApiResponseDto.success("Tenant reactivated successfully", null));
    }

    @PatchMapping("/{tenantId}/cancel")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDto<Void>> cancelTenant(
            @PathVariable UUID tenantId, @AuthenticationPrincipal SuperAdmin admin) {
        tenantService.cancelTenant(tenantId, admin);
        return ResponseEntity.ok(ApiResponseDto.success("Tenant cancelled successfully", null));
    }
}