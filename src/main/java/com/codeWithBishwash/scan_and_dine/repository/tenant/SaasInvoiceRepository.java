package com.codeWithBishwash.scan_and_dine.repository.tenant;

import com.codeWithBishwash.scan_and_dine.entity.tenant.SaasInvoice;
import com.codeWithBishwash.scan_and_dine.enums.tenant.InvoiceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SaasInvoiceRepository extends JpaRepository<SaasInvoice, UUID> {
    List<SaasInvoice> findByTenantId(UUID tenantId);
    Optional<SaasInvoice> findByInvoiceNumber(String invoiceNumber);
    List<SaasInvoice> findByStatus(InvoiceStatus status);
    @Query("SELECT COUNT(i) FROM SaasInvoice i WHERE i.issuedAt >= :start AND i.issuedAt < :end")
    long countByIssuedAtBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}