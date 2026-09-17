package com.codeWithBishwash.scan_and_dine.dto.menu;

import lombok.Builder;
import lombok.Getter;

import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class AddOnGroupResponseDto {
    private UUID id;
    private String name;
    private Boolean required;
    private Integer maxSelections;
    private Integer sortOrder;
    private List<AddOnOptionResponseDto> options;
}