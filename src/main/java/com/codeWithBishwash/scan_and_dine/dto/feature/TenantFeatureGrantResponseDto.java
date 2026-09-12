package com.codeWithBishwash.scan_and_dine.dto.feature;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class TenantFeatureGrantResponseDto {
    private UUID tenantId;
    private String featureKey;
    private Boolean isEnabled;
}