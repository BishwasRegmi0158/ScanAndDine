package com.codeWithBishwash.scan_and_dine.dto.audit;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class PlatformAuditLogResponseDto {
    private UUID id;
    private String adminName;
    private UUID targetTenantId; // nullable
    private String action;
    private LocalDateTime createdAt;
}