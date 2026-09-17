package com.codeWithBishwash.scan_and_dine.dto.menu;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class MenuItemResponseDto {
    private UUID id;
    private UUID categoryId;
    private String categoryName;
    private String name;
    private String description;
    private Long basePrice;
    private Boolean available;
    private Instant lowStockFlaggedAt;
    private UUID flaggedByStaffId;
    private String imageUrl;
    private Integer sortOrder;
    private Boolean active;
    private List<MenuItemVariantResponseDto> variants;
    private List<AddOnGroupResponseDto> addOnGroups;
}