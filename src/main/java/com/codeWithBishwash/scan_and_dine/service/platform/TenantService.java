package com.codeWithBishwash.scan_and_dine.service.platform;

import com.codeWithBishwash.scan_and_dine.dto.tenant.CreateTenantRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.tenant.TenantResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.auth.SuperAdmin;
import com.codeWithBishwash.scan_and_dine.entity.tenant.Tenant;
import com.codeWithBishwash.scan_and_dine.enums.tenant.TenantStatus;
import com.codeWithBishwash.scan_and_dine.exception.InvalidStaffOperationException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.tenant.TenantMapper;
import com.codeWithBishwash.scan_and_dine.repository.tenant.TenantRepository;
import com.codeWithBishwash.scan_and_dine.service.audit.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantService {

    private final TenantRepository tenantRepository;
    private final TenantMapper tenantMapper;
    private final TenantSubscriptionService tenantSubscriptionService;
    private final AuditLogService auditLogService;

    @Transactional
    public TenantResponseDto createTenant(CreateTenantRequestDto dto) {
        Tenant tenant = tenantRepository.save(tenantMapper.toEntity(dto));
        tenantSubscriptionService.createTrialSubscription(tenant);
        return tenantMapper.toResponseDto(tenant);
    }

    @Transactional(readOnly = true)
    public TenantResponseDto getTenant(UUID tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found"));
        return tenantMapper.toResponseDto(tenant);
    }

    @Transactional(readOnly = true)
    public List<TenantResponseDto> listTenants() {
        return tenantRepository.findAll().stream()
                .map(tenantMapper::toResponseDto)
                .toList();
    }

    @Transactional
    public void suspendTenant(UUID tenantId, SuperAdmin admin) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found"));

        if (tenant.getStatus() == TenantStatus.CANCELLED) {
            throw new InvalidStaffOperationException("Cannot suspend a cancelled tenant");
        }

        tenant.setStatus(TenantStatus.SUSPENDED);
        tenantRepository.save(tenant);
        auditLogService.log(admin, tenant, "SUSPEND_TENANT");
    }

    @Transactional
    public void reactivateTenant(UUID tenantId, SuperAdmin admin) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found"));

        if (tenant.getStatus() != TenantStatus.SUSPENDED) {
            throw new InvalidStaffOperationException("Only a suspended tenant can be reactivated");
        }

        tenant.setStatus(TenantStatus.ACTIVE);
        tenantRepository.save(tenant);
        auditLogService.log(admin, tenant, "REACTIVATE_TENANT");
    }

    @Transactional
    public void cancelTenant(UUID tenantId, SuperAdmin admin) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found"));

        tenant.setStatus(TenantStatus.CANCELLED);
        tenantRepository.save(tenant);
        auditLogService.log(admin, tenant, "CANCEL_TENANT");
    }
}