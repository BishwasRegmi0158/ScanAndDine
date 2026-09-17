package com.codeWithBishwash.scan_and_dine.mapper.tenant;

import com.codeWithBishwash.scan_and_dine.dto.invoice.InvoiceResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.tenant.SaasInvoice;
import org.springframework.stereotype.Component;

@Component
public class SaasInvoiceMapper {
    public InvoiceResponseDto toResponseDto(SaasInvoice invoice) {
        return InvoiceResponseDto.builder()
                .id(invoice.getId())
                .invoiceNumber(invoice.getInvoiceNumber())
                .tenantId(invoice.getTenant().getId())
                .amount(invoice.getAmount())
                .issuedAt(invoice.getIssuedAt())
                .dueAt(invoice.getDueAt())
                .status(invoice.getStatus())
                .paidAt(invoice.getPaidAt())
                .notes(invoice.getNotes())
                .build();
    }
}