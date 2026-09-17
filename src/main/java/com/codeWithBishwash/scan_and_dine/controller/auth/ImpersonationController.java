package com.codeWithBishwash.scan_and_dine.controller.auth;

import com.codeWithBishwash.scan_and_dine.dto.admin.ImpersonationRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.admin.ImpersonationResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.auth.SuperAdmin;
import com.codeWithBishwash.scan_and_dine.service.auth.ImpersonationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/tenants/{tenantId}/impersonate")
@RequiredArgsConstructor
public class ImpersonationController {

    private final ImpersonationService impersonationService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'SUPPORT_AGENT')")
    public ResponseEntity<ApiResponseDto<ImpersonationResponseDto>> startImpersonation(
            @PathVariable UUID tenantId,
            @RequestBody ImpersonationRequestDto dto,
            @AuthenticationPrincipal SuperAdmin admin) {
        return ResponseEntity.ok(ApiResponseDto.success(
                "Impersonation session started successfully", impersonationService.startImpersonation(tenantId, dto, admin)));
    }
}