package com.codeWithBishwash.scan_and_dine.service.platform;

import com.codeWithBishwash.scan_and_dine.dto.feature.TenantFeatureGrantResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.feature.ToggleFeatureGrantRequestDto;
import com.codeWithBishwash.scan_and_dine.entity.tenant.PlatformFeature;
import com.codeWithBishwash.scan_and_dine.entity.auth.SuperAdmin;
import com.codeWithBishwash.scan_and_dine.entity.tenant.Tenant;
import com.codeWithBishwash.scan_and_dine.entity.tenant.TenantFeatureGrant;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.tenant.TenantFeatureGrantMapper;
import com.codeWithBishwash.scan_and_dine.repository.tenant.PlatformFeatureRepository;
import com.codeWithBishwash.scan_and_dine.repository.tenant.TenantFeatureGrantRepository;
import com.codeWithBishwash.scan_and_dine.repository.tenant.TenantRepository;
import com.codeWithBishwash.scan_and_dine.service.audit.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantFeatureGrantService {

    private final TenantFeatureGrantRepository tenantFeatureGrantRepository;
    private final TenantRepository tenantRepository;
    private final PlatformFeatureRepository platformFeatureRepository;
    private final TenantFeatureGrantMapper tenantFeatureGrantMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public TenantFeatureGrantResponseDto toggleFeature(UUID tenantId, ToggleFeatureGrantRequestDto dto, SuperAdmin admin) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found"));

        PlatformFeature feature = platformFeatureRepository.findByFeatureKey(dto.getFeatureKey())
                .orElseThrow(() -> new ResourceNotFoundException("Feature not found: " + dto.getFeatureKey()));

        TenantFeatureGrant grant = tenantFeatureGrantRepository
                .findByTenantIdAndFeature_FeatureKey(tenantId, dto.getFeatureKey())
                .orElseGet(() -> TenantFeatureGrant.builder()
                        .tenant(tenant)
                        .feature(feature)
                        .build());

        grant.setIsEnabled(dto.getEnabled());
        TenantFeatureGrant saved = tenantFeatureGrantRepository.save(grant);

        auditLogService.log(admin, tenant, "FEATURE_GRANT_TOGGLED");
        return tenantFeatureGrantMapper.toResponseDto(saved);
    }

    @Transactional(readOnly = true)
    public List<TenantFeatureGrantResponseDto> listGrantsForTenant(UUID tenantId) {
        return tenantFeatureGrantRepository.findByTenantId(tenantId).stream()
                .map(tenantFeatureGrantMapper::toResponseDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean isFeatureEnabled(UUID tenantId, String featureKey) {
        return tenantFeatureGrantRepository
                .existsByTenantIdAndFeature_FeatureKeyAndIsEnabledTrue(tenantId, featureKey);
    }
}