package com.codeWithBishwash.scan_and_dine.service.platform;

import com.codeWithBishwash.scan_and_dine.dto.invoice.CreateInvoiceRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.invoice.InvoiceResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.invoice.MarkInvoicePaidRequestDto;
import com.codeWithBishwash.scan_and_dine.entity.tenant.SaasInvoice;
import com.codeWithBishwash.scan_and_dine.entity.auth.SuperAdmin;
import com.codeWithBishwash.scan_and_dine.entity.tenant.Tenant;
import com.codeWithBishwash.scan_and_dine.entity.tenant.TenantSubscription;
import com.codeWithBishwash.scan_and_dine.enums.tenant.BillingCycle;
import com.codeWithBishwash.scan_and_dine.enums.tenant.InvoiceStatus;
import com.codeWithBishwash.scan_and_dine.enums.tenant.SubscriptionStatus;
import com.codeWithBishwash.scan_and_dine.exception.InvalidStaffOperationException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.tenant.SaasInvoiceMapper;
import com.codeWithBishwash.scan_and_dine.repository.tenant.SaasInvoiceRepository;
import com.codeWithBishwash.scan_and_dine.repository.tenant.TenantRepository;
import com.codeWithBishwash.scan_and_dine.repository.tenant.TenantSubscriptionRepository;
import com.codeWithBishwash.scan_and_dine.service.audit.AuditLogService;
import com.codeWithBishwash.scan_and_dine.service.document.PdfGenerationService;
import com.codeWithBishwash.scan_and_dine.service.notification.EmailMessageFactoryService;
import com.codeWithBishwash.scan_and_dine.service.notification.EmailService;
import com.codeWithBishwash.scan_and_dine.utils.SequentialNumberGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SaasInvoiceService {

    private final SaasInvoiceRepository saasInvoiceRepository;
    private final TenantRepository tenantRepository;
    private final TenantSubscriptionRepository tenantSubscriptionRepository;
    private final SaasInvoiceMapper saasInvoiceMapper;
    private final SequentialNumberGenerator sequentialNumberGenerator;
    private final PdfGenerationService pdfGenerationService;
    private final EmailService emailService;
    private final EmailMessageFactoryService emailMessageFactoryService;
    private final AuditLogService auditLogService;

    @Value("${app.invoice.due-days}")
    private int invoiceDueDays;

    @Transactional
    public InvoiceResponseDto createInvoice(UUID tenantId, CreateInvoiceRequestDto dto, SuperAdmin admin) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found"));

        TenantSubscription subscription = tenantSubscriptionRepository
                .findByTenantIdAndStatus(tenantId, SubscriptionStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("No active subscription for this tenant"));

        BigDecimal amount = dto.getAmount() != null
                ? dto.getAmount()
                : (subscription.getBillingCycle() == BillingCycle.YEARLY
                   ? subscription.getPlan().getPriceYearly()
                   : subscription.getPlan().getPriceMonthly());

        int currentYear = LocalDateTime.now().getYear();
        LocalDateTime yearStart = LocalDateTime.of(currentYear, 1, 1, 0, 0);
        LocalDateTime yearEnd = LocalDateTime.of(currentYear + 1, 1, 1, 0, 0);
        long countThisYear = saasInvoiceRepository.countByIssuedAtBetween(yearStart, yearEnd);

        String invoiceNumber = sequentialNumberGenerator.generate("INV", currentYear, countThisYear);

        SaasInvoice invoice = SaasInvoice.builder()
                .invoiceNumber(invoiceNumber)
                .tenant(tenant)
                .subscription(subscription)
                .amount(amount)
                .issuedAt(LocalDateTime.now())
                .dueAt(LocalDateTime.now().plusDays(invoiceDueDays))
                .status(InvoiceStatus.UNPAID)
                .build();

        SaasInvoice saved = saasInvoiceRepository.save(invoice);

        byte[] pdfBytes = pdfGenerationService.generateInvoicePdf(saved, tenant);

        EmailMessageFactoryService.EmailMessage email =
                emailMessageFactoryService.invoiceMessage(tenant.getRestaurantName(), invoiceNumber);

        emailService.sendEmailWithAttachment(
                tenant.getOwnerEmail(),
                email.subject(),
                email.body(),
                pdfBytes,
                invoiceNumber + ".pdf"
        );

        auditLogService.log(admin, tenant, "INVOICE_CREATED");
        return saasInvoiceMapper.toResponseDto(saved);
    }

    @Transactional
    public InvoiceResponseDto markPaid(UUID invoiceId, MarkInvoicePaidRequestDto dto, SuperAdmin admin) {
        SaasInvoice invoice = saasInvoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new InvalidStaffOperationException("Invoice is already marked paid");
        }

        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setPaidAt(LocalDateTime.now());
        invoice.setNotes(dto.getNotes());

        SaasInvoice saved = saasInvoiceRepository.save(invoice);
        auditLogService.log(admin, invoice.getTenant(), "INVOICE_MARKED_PAID");
        return saasInvoiceMapper.toResponseDto(saved);
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponseDto> listByTenant(UUID tenantId) {
        return saasInvoiceRepository.findByTenantId(tenantId).stream()
                .map(saasInvoiceMapper::toResponseDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public InvoiceResponseDto getInvoice(UUID invoiceId) {
        SaasInvoice invoice = saasInvoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        return saasInvoiceMapper.toResponseDto(invoice);
    }
}