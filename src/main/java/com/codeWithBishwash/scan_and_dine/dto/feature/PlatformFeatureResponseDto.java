package com.codeWithBishwash.scan_and_dine.dto.feature;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class PlatformFeatureResponseDto {
    private UUID id;
    private String featureKey;
    private String description;
}