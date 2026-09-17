package com.codeWithBishwash.scan_and_dine.dto.menu;

import lombok.Data;

import java.util.UUID;

@Data
public class MenuCategoryRequestDto {
    private String name;
    private UUID parentCategoryId;
    private Integer sortOrder;
    private Boolean active;
}