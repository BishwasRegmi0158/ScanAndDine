package com.codeWithBishwash.scan_and_dine.dto.menu;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class MenuItemResponseDto {
    private UUID id;
    private UUID categoryId;
    private String name;
    private String description;
    private Long price;
    private Boolean available;
    private String imageUrl;
    private Integer sortOrder;
    private Boolean active;
}