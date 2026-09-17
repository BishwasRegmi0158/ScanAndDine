package com.codeWithBishwash.scan_and_dine.controller.platform;

import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.invoice.CreateInvoiceRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.invoice.InvoiceResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.invoice.MarkInvoicePaidRequestDto;
import com.codeWithBishwash.scan_and_dine.entity.auth.SuperAdmin;
import com.codeWithBishwash.scan_and_dine.service.platform.SaasInvoiceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/tenants/{tenantId}/invoices")
@RequiredArgsConstructor
public class SaasInvoiceController {

    private final SaasInvoiceService saasInvoiceService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BILLING_ADMIN')")
    public ResponseEntity<ApiResponseDto<InvoiceResponseDto>> createInvoice(
            @PathVariable UUID tenantId,
            @Valid @RequestBody CreateInvoiceRequestDto dto,
            @AuthenticationPrincipal SuperAdmin admin) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Invoice created and emailed successfully",
                        saasInvoiceService.createInvoice(tenantId, dto, admin)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BILLING_ADMIN')")
    public ResponseEntity<ApiResponseDto<List<InvoiceResponseDto>>> listByTenant(@PathVariable UUID tenantId) {
        return ResponseEntity.ok(ApiResponseDto.success("Invoices retrieved successfully",
                saasInvoiceService.listByTenant(tenantId)));
    }

    @GetMapping("/{invoiceId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BILLING_ADMIN')")
    public ResponseEntity<ApiResponseDto<InvoiceResponseDto>> getInvoice(
            @PathVariable UUID tenantId, @PathVariable UUID invoiceId) {
        return ResponseEntity.ok(ApiResponseDto.success("Invoice retrieved successfully",
                saasInvoiceService.getInvoice(invoiceId)));
    }

    @PatchMapping("/{invoiceId}/mark-paid")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BILLING_ADMIN')")
    public ResponseEntity<ApiResponseDto<InvoiceResponseDto>> markPaid(
            @PathVariable UUID tenantId, @PathVariable UUID invoiceId,
            @Valid @RequestBody MarkInvoicePaidRequestDto dto,
            @AuthenticationPrincipal SuperAdmin admin) {
        return ResponseEntity.ok(ApiResponseDto.success("Invoice marked as paid",
                saasInvoiceService.markPaid(invoiceId, dto, admin)));
    }
}