package com.codeWithBishwash.scan_and_dine.controller.platform;

import com.codeWithBishwash.scan_and_dine.dto.audit.PlatformAuditLogResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.service.platform.PlatformAuditLogQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/audit-logs")
@RequiredArgsConstructor
public class PlatformAuditLogController {

    private final PlatformAuditLogQueryService platformAuditLogQueryService;

    @GetMapping("/by-admin/{adminId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDto<List<PlatformAuditLogResponseDto>>> getByAdmin(@PathVariable UUID adminId) {
        return ResponseEntity.ok(ApiResponseDto.success("Audit logs retrieved successfully",
                platformAuditLogQueryService.getByAdmin(adminId)));
    }

    @GetMapping("/by-tenant/{tenantId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDto<List<PlatformAuditLogResponseDto>>> getByTenant(@PathVariable UUID tenantId) {
        return ResponseEntity.ok(ApiResponseDto.success("Audit logs retrieved successfully",
                platformAuditLogQueryService.getByTenant(tenantId)));
    }
}