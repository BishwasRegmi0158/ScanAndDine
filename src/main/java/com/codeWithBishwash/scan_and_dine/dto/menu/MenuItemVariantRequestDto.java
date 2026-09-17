package com.codeWithBishwash.scan_and_dine.dto.menu;

import lombok.Data;

import java.util.UUID;

@Data
public class MenuItemVariantRequestDto {
    private UUID id;
    private String name;
    private Long price;
    private Integer sortOrder;
}