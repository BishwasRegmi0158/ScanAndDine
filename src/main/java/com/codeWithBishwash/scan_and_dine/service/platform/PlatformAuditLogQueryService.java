package com.codeWithBishwash.scan_and_dine.service.platform;

import com.codeWithBishwash.scan_and_dine.dto.audit.PlatformAuditLogResponseDto;
import com.codeWithBishwash.scan_and_dine.mapper.audit.PlatformAuditLogMapper;
import com.codeWithBishwash.scan_and_dine.repository.audit.PlatformAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlatformAuditLogQueryService {

    private final PlatformAuditLogRepository platformAuditLogRepository;
    private final PlatformAuditLogMapper platformAuditLogMapper;

    @Transactional(readOnly = true)
    public List<PlatformAuditLogResponseDto> getByAdmin(UUID adminId) {
        return platformAuditLogRepository.findByAdminIdOrderByCreatedAtDesc(adminId).stream()
                .map(platformAuditLogMapper::toResponseDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PlatformAuditLogResponseDto> getByTenant(UUID tenantId) {
        return platformAuditLogRepository.findByTargetTenantIdOrderByCreatedAtDesc(tenantId).stream()
                .map(platformAuditLogMapper::toResponseDto)
                .toList();
    }
}