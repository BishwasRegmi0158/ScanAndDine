package com.codeWithBishwash.scan_and_dine.mapper.menu;

import com.codeWithBishwash.scan_and_dine.dto.menu.MenuCategoryRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.menu.MenuCategoryResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.menu.MenuCategory;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class MenuCategoryMapper {

    public MenuCategory toEntity(MenuCategoryRequestDto dto, Restaurant restaurant, MenuCategory parentCategory) {
        return MenuCategory.builder()
                .restaurant(restaurant)
                .parentCategory(parentCategory)
                .name(dto.getName().trim())
                .prepStation(dto.getPrepStation())
                .sortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 1)
                .active(true)
                .build();
    }

    public void updateEntity(MenuCategory category, MenuCategoryRequestDto dto, MenuCategory resolvedParent) {
        if (dto.getParentCategoryId() != null) {
            category.setParentCategory(resolvedParent);
        }
        if (dto.getName() != null) {
            category.setName(dto.getName().trim());
        }
        if (dto.getPrepStation() != null) {
            category.setPrepStation(dto.getPrepStation());
        }
        if (dto.getSortOrder() != null) {
            category.setSortOrder(dto.getSortOrder());
        }
        if (dto.getActive() != null) {
            category.setActive(dto.getActive());
        }
    }

    // Simple form — subCategories render with itemCount=0. Use the Map overload below
    // when accurate nested counts are needed (e.g. staff dashboard).
    public MenuCategoryResponseDto toResponseDto(MenuCategory category, long itemCount) {
        return toResponseDto(category, itemCount, Map.of());
    }

    // itemCounts: categoryId -> count, pre-fetched by the service (one query for the whole
    // tree) so the mapper never queries the DB itself and every level gets a real count.
    public MenuCategoryResponseDto toResponseDto(MenuCategory category, long itemCount, Map<UUID, Long> itemCounts) {
        List<MenuCategoryResponseDto> subCategoryDtos = List.of();
        if (category.getSubCategories() != null && !category.getSubCategories().isEmpty()) {
            subCategoryDtos = category.getSubCategories().stream()
                    .map(sub -> toResponseDto(sub, itemCounts.getOrDefault(sub.getId(), 0L), itemCounts))
                    .toList();
        }

        return MenuCategoryResponseDto.builder()
                .id(category.getId())
                .parentCategoryId(category.getParentCategory() != null ? category.getParentCategory().getId() : null)
                .name(category.getName())
                .sortOrder(category.getSortOrder())
                .active(category.getActive())
                .itemCount(itemCount)
                .subCategories(subCategoryDtos)
                .build();
    }
}