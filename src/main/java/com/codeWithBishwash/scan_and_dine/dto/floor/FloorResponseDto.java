package com.codeWithBishwash.scan_and_dine.dto.floor;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
public class FloorResponseDto {
    private UUID id;
    private String name;
    private Boolean isActive;
}