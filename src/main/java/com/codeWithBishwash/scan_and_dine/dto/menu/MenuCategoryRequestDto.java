package com.codeWithBishwash.scan_and_dine.dto.menu;

import lombok.Data;

@Data
public class MenuCategoryRequestDto {
    private String name;
    private Integer sortOrder;
    private Boolean active;
}