package com.codeWithBishwash.scan_and_dine.repository;

import com.codeWithBishwash.scan_and_dine.entity.PlatformAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PlatformAuditLogRepository extends JpaRepository<PlatformAuditLog, UUID> {
    List<PlatformAuditLog> findByAdminIdOrderByCreatedAtDesc(UUID adminId);
    List<PlatformAuditLog> findByTargetTenantIdOrderByCreatedAtDesc(UUID targetTenantId);
}