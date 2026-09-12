package com.codeWithBishwash.scan_and_dine.dto.feature;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;

@Getter
public class ToggleFeatureGrantRequestDto {
    @NotBlank
    private String featureKey;

    @NotNull
    private Boolean enabled;
}