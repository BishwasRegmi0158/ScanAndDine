package com.codeWithBishwash.scan_and_dine.dto.menu;

import lombok.Builder;
import lombok.Getter;

import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class MenuCategoryResponseDto {
    private UUID id;
    private UUID parentCategoryId;
    private String name;
    private Integer sortOrder;
    private Boolean active;
    private long itemCount;
    private List<MenuCategoryResponseDto> subCategories;
}