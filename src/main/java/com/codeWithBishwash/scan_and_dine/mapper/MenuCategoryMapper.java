package com.codeWithBishwash.scan_and_dine.mapper;

import com.codeWithBishwash.scan_and_dine.dto.menu.MenuCategoryRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.menu.MenuCategoryResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.MenuCategory;
import com.codeWithBishwash.scan_and_dine.entity.Restaurant;
import org.springframework.stereotype.Component;

@Component
public class MenuCategoryMapper {

    // DTO -> Entity (create only)
    public MenuCategory toEntity(MenuCategoryRequestDto dto, Restaurant restaurant) {
        return MenuCategory.builder()
                .restaurant(restaurant)
                .name(dto.getName().trim())
                .sortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0)
                .active(true) // active is PATCH-only in practice; ignored on create
                .build();
    }


    public void updateEntity(MenuCategory category, MenuCategoryRequestDto dto) {
        if (dto.getName() != null) {
            category.setName(dto.getName().trim());
        }
        if (dto.getSortOrder() != null) {
            category.setSortOrder(dto.getSortOrder());
        }
        if (dto.getActive() != null) {
            category.setActive(dto.getActive());
        }
    }


    public MenuCategoryResponseDto toResponseDto(MenuCategory category, long itemCount) {
        return MenuCategoryResponseDto.builder()
                .id(category.getId())
                .name(category.getName())
                .sortOrder(category.getSortOrder())
                .active(category.getActive())
                .itemCount(itemCount)
                .build();
    }
}