package com.codeWithBishwash.scan_and_dine.dto.invoice;

import com.codeWithBishwash.scan_and_dine.enums.tenant.InvoiceStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class InvoiceResponseDto {
    private UUID id;
    private String invoiceNumber;
    private UUID tenantId;
    private BigDecimal amount;
    private LocalDateTime issuedAt;
    private LocalDateTime dueAt;
    private InvoiceStatus status;
    private LocalDateTime paidAt;
    private String notes;
}