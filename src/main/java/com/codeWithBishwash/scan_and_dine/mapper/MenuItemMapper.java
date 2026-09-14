package com.codeWithBishwash.scan_and_dine.mapper;

import com.codeWithBishwash.scan_and_dine.dto.menu.LowStockAlertResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.menu.MenuItemRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.menu.MenuItemResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.MenuCategory;
import com.codeWithBishwash.scan_and_dine.entity.MenuItem;
import com.codeWithBishwash.scan_and_dine.entity.Restaurant;
import org.springframework.stereotype.Component;

@Component
public class MenuItemMapper {

    // DTO -> Entity
    public MenuItem toEntity(MenuItemRequestDto dto, Restaurant restaurant, MenuCategory category) {
        return MenuItem.builder()
                .restaurant(restaurant)
                .category(category)
                .name(dto.getName().trim())
                .description(dto.getDescription())
                .price(dto.getPrice())
                .available(dto.getAvailable() != null ? dto.getAvailable() : true)
                .imageUrl(dto.getImageUrl())
                .sortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0)
                .active(true)
                .build();
    }

    public void updateEntity(MenuItem item, MenuItemRequestDto dto, MenuCategory newCategory) {
        if (newCategory != null) {
            item.setCategory(newCategory);
        }
        if (dto.getName() != null) {
            item.setName(dto.getName().trim());
        }
        if (dto.getDescription() != null) {
            item.setDescription(dto.getDescription());
        }
        if (dto.getPrice() != null) {
            item.setPrice(dto.getPrice());
        }
        if (dto.getAvailable() != null) {
            item.setAvailable(dto.getAvailable());
        }
        if (dto.getImageUrl() != null) {
            item.setImageUrl(dto.getImageUrl());
        }
        if (dto.getSortOrder() != null) {
            item.setSortOrder(dto.getSortOrder());
        }
        if (dto.getActive() != null) {
            item.setActive(dto.getActive()); // reactivate (true) or re-deactivate (false) via PATCH
        }
    }

    // Entity -> DTO
    public MenuItemResponseDto toResponseDto(MenuItem item) {
        return MenuItemResponseDto.builder()
                .id(item.getId())
                .categoryId(item.getCategory().getId())
                .name(item.getName())
                .description(item.getDescription())
                .price(item.getPrice())
                .available(item.getAvailable())
                .imageUrl(item.getImageUrl())
                .sortOrder(item.getSortOrder())
                .active(item.getActive())
                .build();
    }

    public LowStockAlertResponseDto toLowStockAlertDto(MenuItem item) {
        return LowStockAlertResponseDto.builder()
                .itemId(item.getId())
                .itemName(item.getName())
                .categoryId(item.getCategory().getId())
                .flaggedByStaffId(item.getFlaggedByStaffId())
                .flaggedAt(item.getLowStockFlaggedAt())
                .build();
    }
}