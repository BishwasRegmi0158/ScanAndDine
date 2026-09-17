package com.codeWithBishwash.scan_and_dine.mapper.menu;

import com.codeWithBishwash.scan_and_dine.dto.menu.*;
import com.codeWithBishwash.scan_and_dine.entity.MenuCategory;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.menu.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class MenuItemMapper {

    public MenuItem toEntity(MenuItemRequestDto dto, Restaurant restaurant, MenuCategory category) {
        MenuItem item = MenuItem.builder()
                .restaurant(restaurant)
                .category(category)
                .name(dto.getName().trim())
                .description(dto.getDescription())
                .basePrice(dto.getBasePrice())
                .available(dto.getAvailable() != null ? dto.getAvailable() : true)
                .imageUrl(dto.getImageUrl())
                .sortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0)
                .active(true)
                .variants(new ArrayList<>())
                .addOnGroups(new ArrayList<>())
                .build();

        if (dto.getVariants() != null) {
            dto.getVariants().forEach(v -> item.getVariants().add(toVariantEntity(v, item)));
        }
        if (dto.getAddOnGroups() != null) {
            dto.getAddOnGroups().forEach(g -> item.getAddOnGroups().add(toAddOnGroupEntity(g, item)));
        }
        return item;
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
        if (dto.getBasePrice() != null) {
            item.setBasePrice(dto.getBasePrice());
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
            item.setActive(dto.getActive());
        }
        if (dto.getVariants() != null) {
            syncVariants(item, dto.getVariants());
        }
        if (dto.getAddOnGroups() != null) {
            syncAddOnGroups(item, dto.getAddOnGroups());
        }
    }

    // --- sync helpers: match existing children by id, update in place, add new (id==null),
    // and clear()+addAll() (never reassign the list) so orphanRemoval deletes what's missing ---

    private void syncVariants(MenuItem item, List<MenuItemVariantRequestDto> incoming) {
        Map<UUID, MenuItemVariant> existingById = new HashMap<>();
        item.getVariants().forEach(v -> { if (v.getId() != null) existingById.put(v.getId(), v); });

        List<MenuItemVariant> result = new ArrayList<>();
        for (MenuItemVariantRequestDto dto : incoming) {
            if (dto.getId() != null && existingById.containsKey(dto.getId())) {
                MenuItemVariant existing = existingById.get(dto.getId());
                if (dto.getName() != null) existing.setName(dto.getName().trim());
                if (dto.getPrice() != null) existing.setPrice(dto.getPrice());
                if (dto.getSortOrder() != null) existing.setSortOrder(dto.getSortOrder());
                result.add(existing);
            } else {
                result.add(toVariantEntity(dto, item));
            }
        }
        item.getVariants().clear();
        item.getVariants().addAll(result);
    }

    private void syncAddOnGroups(MenuItem item, List<AddOnGroupRequestDto> incoming) {
        Map<UUID, AddOnGroup> existingById = new HashMap<>();
        item.getAddOnGroups().forEach(g -> { if (g.getId() != null) existingById.put(g.getId(), g); });

        List<AddOnGroup> result = new ArrayList<>();
        for (AddOnGroupRequestDto dto : incoming) {
            AddOnGroup group;
            if (dto.getId() != null && existingById.containsKey(dto.getId())) {
                group = existingById.get(dto.getId());
                if (dto.getName() != null) group.setName(dto.getName().trim());
                if (dto.getRequired() != null) group.setRequired(dto.getRequired());
                if (dto.getMaxSelections() != null) group.setMaxSelections(dto.getMaxSelections());
                if (dto.getSortOrder() != null) group.setSortOrder(dto.getSortOrder());
            } else {
                group = toAddOnGroupEntity(dto, item);
            }
            if (dto.getOptions() != null) {
                syncAddOnOptions(group, dto.getOptions());
            }
            result.add(group);
        }
        item.getAddOnGroups().clear();
        item.getAddOnGroups().addAll(result);
    }

    private void syncAddOnOptions(AddOnGroup group, List<AddOnOptionRequestDto> incoming) {
        Map<UUID, AddOnOption> existingById = new HashMap<>();
        group.getOptions().forEach(o -> { if (o.getId() != null) existingById.put(o.getId(), o); });

        List<AddOnOption> result = new ArrayList<>();
        for (AddOnOptionRequestDto dto : incoming) {
            if (dto.getId() != null && existingById.containsKey(dto.getId())) {
                AddOnOption existing = existingById.get(dto.getId());
                if (dto.getName() != null) existing.setName(dto.getName().trim());
                if (dto.getExtraPrice() != null) existing.setExtraPrice(dto.getExtraPrice());
                if (dto.getSortOrder() != null) existing.setSortOrder(dto.getSortOrder());
                result.add(existing);
            } else {
                result.add(toOptionEntity(dto, group));
            }
        }
        group.getOptions().clear();
        group.getOptions().addAll(result);
    }

    private MenuItemVariant toVariantEntity(MenuItemVariantRequestDto dto, MenuItem item) {
        return MenuItemVariant.builder()
                .menuItem(item)
                .name(dto.getName().trim())
                .price(dto.getPrice())
                .sortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0)
                .build();
    }

    private AddOnGroup toAddOnGroupEntity(AddOnGroupRequestDto dto, MenuItem item) {
        AddOnGroup group = AddOnGroup.builder()
                .menuItem(item)
                .name(dto.getName().trim())
                .required(dto.getRequired() != null ? dto.getRequired() : false)
                .maxSelections(dto.getMaxSelections() != null ? dto.getMaxSelections() : 1)
                .sortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0)
                .options(new ArrayList<>())
                .build();
        if (dto.getOptions() != null) {
            dto.getOptions().forEach(o -> group.getOptions().add(toOptionEntity(o, group)));
        }
        return group;
    }

    private AddOnOption toOptionEntity(AddOnOptionRequestDto dto, AddOnGroup group) {
        return AddOnOption.builder()
                .addOnGroup(group)
                .name(dto.getName().trim())
                .extraPrice(dto.getExtraPrice() != null ? dto.getExtraPrice() : 0L)
                .sortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0)
                .build();
    }

    // --- response mapping ---

    public MenuItemResponseDto toResponseDto(MenuItem item) {
        return MenuItemResponseDto.builder()
                .id(item.getId())
                .categoryId(item.getCategory().getId())
                .categoryName(item.getCategory().getName())
                .name(item.getName())
                .description(item.getDescription())
                .basePrice(item.getBasePrice())
                .available(item.getAvailable())
                .lowStockFlaggedAt(item.getLowStockFlaggedAt())
                .flaggedByStaffId(item.getFlaggedByStaffId())
                .imageUrl(item.getImageUrl())
                .sortOrder(item.getSortOrder())
                .active(item.getActive())
                .variants(toVariantResponseDtoList(item.getVariants()))
                .addOnGroups(toAddOnGroupResponseDtoList(item.getAddOnGroups()))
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

    private List<MenuItemVariantResponseDto> toVariantResponseDtoList(List<MenuItemVariant> variants) {
        if (variants == null) return List.of();
        return variants.stream()
                .map(v -> MenuItemVariantResponseDto.builder()
                        .id(v.getId()).name(v.getName()).price(v.getPrice()).sortOrder(v.getSortOrder())
                        .build())
                .toList();
    }

    private List<AddOnGroupResponseDto> toAddOnGroupResponseDtoList(List<AddOnGroup> groups) {
        if (groups == null) return List.of();
        return groups.stream()
                .map(g -> AddOnGroupResponseDto.builder()
                        .id(g.getId()).name(g.getName()).required(g.getRequired())
                        .maxSelections(g.getMaxSelections()).sortOrder(g.getSortOrder())
                        .options(toAddOnOptionResponseDtoList(g.getOptions()))
                        .build())
                .toList();
    }

    private List<AddOnOptionResponseDto> toAddOnOptionResponseDtoList(List<AddOnOption> options) {
        if (options == null) return List.of();
        return options.stream()
                .map(o -> AddOnOptionResponseDto.builder()
                        .id(o.getId()).name(o.getName())
                        .extraPrice(o.getExtraPrice()).sortOrder(o.getSortOrder())
                        .build())
                .toList();
    }
}