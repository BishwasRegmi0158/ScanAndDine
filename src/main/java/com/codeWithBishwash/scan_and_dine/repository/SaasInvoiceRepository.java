package com.codeWithBishwash.scan_and_dine.repository;

import com.codeWithBishwash.scan_and_dine.entity.SaasInvoice;
import com.codeWithBishwash.scan_and_dine.enums.InvoiceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SaasInvoiceRepository extends JpaRepository<SaasInvoice, UUID> {
    List<SaasInvoice> findByTenantId(UUID tenantId);
    Optional<SaasInvoice> findByInvoiceNumber(String invoiceNumber);
    List<SaasInvoice> findByStatus(InvoiceStatus status);
}