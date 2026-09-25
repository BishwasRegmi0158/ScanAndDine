package com.codeWithBishwash.scan_and_dine.dto.floor;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class CreateFloorRequestDto {
    @NotBlank
    private String name;
}