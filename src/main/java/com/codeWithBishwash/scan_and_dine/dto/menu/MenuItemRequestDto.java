package com.codeWithBishwash.scan_and_dine.dto.menu;

import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class MenuItemRequestDto {
    private UUID categoryId;
    private String name;
    private String description;
    private Long basePrice;
    private Boolean available;
    private String imageUrl;
    private Integer sortOrder;
    private Boolean active;
    private List<MenuItemVariantRequestDto> variants;
    private List<AddOnGroupRequestDto> addOnGroups;
}