package com.codeWithBishwash.scan_and_dine.dto.menu;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class AddOnOptionResponseDto {
    private UUID id;
    private String name;
    private Long extraPrice;
    private Integer sortOrder;
}