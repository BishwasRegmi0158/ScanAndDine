package com.codeWithBishwash.scan_and_dine.dto.floor;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class UpdateFloorRequestDto {
    private String name;
    private Boolean isActive;
}