package com.codeWithBishwash.scan_and_dine.service.audit;

import com.codeWithBishwash.scan_and_dine.entity.audit.PlatformAuditLog;
import com.codeWithBishwash.scan_and_dine.entity.auth.SuperAdmin;
import com.codeWithBishwash.scan_and_dine.entity.tenant.Tenant;
import com.codeWithBishwash.scan_and_dine.repository.audit.PlatformAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final PlatformAuditLogRepository platformAuditLogRepository;


    // Builds a log row and saves it

    @Transactional
    public void log(SuperAdmin admin, Tenant targetTenant, String action) {
        PlatformAuditLog entry = PlatformAuditLog.builder()
                .admin(admin)
                .targetTenant(targetTenant)
                .action(action)
                .build();

        platformAuditLogRepository.save(entry);
    }
}