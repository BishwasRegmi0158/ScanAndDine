package com.codeWithBishwash.scan_and_dine.mapper.tenant;

import com.codeWithBishwash.scan_and_dine.dto.feature.TenantFeatureGrantResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.tenant.TenantFeatureGrant;
import org.springframework.stereotype.Component;

@Component
public class TenantFeatureGrantMapper {

    public TenantFeatureGrantResponseDto toResponseDto(TenantFeatureGrant grant) {
        return TenantFeatureGrantResponseDto.builder()
                .tenantId(grant.getTenant().getId())
                .featureKey(grant.getFeature().getFeatureKey())
                .isEnabled(grant.getIsEnabled())
                .build();
    }
}