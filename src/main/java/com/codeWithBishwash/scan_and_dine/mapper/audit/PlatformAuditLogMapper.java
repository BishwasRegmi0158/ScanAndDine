package com.codeWithBishwash.scan_and_dine.mapper.audit;

import com.codeWithBishwash.scan_and_dine.dto.audit.PlatformAuditLogResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.audit.PlatformAuditLog;
import org.springframework.stereotype.Component;

@Component
public class PlatformAuditLogMapper {

    public PlatformAuditLogResponseDto toResponseDto(PlatformAuditLog log) {
        return PlatformAuditLogResponseDto.builder()
                .id(log.getId())
                .adminName(log.getAdmin().getFullName())
                .targetTenantId(log.getTargetTenant() != null ? log.getTargetTenant().getId() : null)
                .action(log.getAction())
                .createdAt(log.getCreatedAt())
                .build();
    }
}