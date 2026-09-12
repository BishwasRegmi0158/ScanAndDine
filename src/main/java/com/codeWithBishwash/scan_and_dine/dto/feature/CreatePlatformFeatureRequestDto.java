package com.codeWithBishwash.scan_and_dine.dto.feature;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;

@Getter
public class CreatePlatformFeatureRequestDto {
    @NotBlank
    private String featureKey;

    private String description;
}