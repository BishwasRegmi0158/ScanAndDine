package com.codeWithBishwash.scan_and_dine.mapper.tenant;

import com.codeWithBishwash.scan_and_dine.dto.feature.CreatePlatformFeatureRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.feature.PlatformFeatureResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.tenant.PlatformFeature;
import org.springframework.stereotype.Component;

@Component
public class PlatformFeatureMapper {

    public PlatformFeature toEntity(CreatePlatformFeatureRequestDto dto) {
        return PlatformFeature.builder()
                .featureKey(dto.getFeatureKey())
                .description(dto.getDescription())
                .build();
    }

    public PlatformFeatureResponseDto toResponseDto(PlatformFeature feature) {
        return PlatformFeatureResponseDto.builder()
                .id(feature.getId())
                .featureKey(feature.getFeatureKey())
                .description(feature.getDescription())
                .build();
    }
}