package com.codeWithBishwash.scan_and_dine.service.menu;

import com.codeWithBishwash.scan_and_dine.dto.menu.*;
import com.codeWithBishwash.scan_and_dine.entity.menu.MenuCategory;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.menu.MenuItem;
import com.codeWithBishwash.scan_and_dine.exception.MenuValidationException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.menu.MenuItemMapper;
import com.codeWithBishwash.scan_and_dine.repository.menu.MenuCategoryRepository;
import com.codeWithBishwash.scan_and_dine.repository.menu.MenuItemRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MenuItemService {

    private static final int MAX_NAME_LENGTH = 120;

    private final MenuItemRepository menuItemRepository;
    private final MenuCategoryRepository menuCategoryRepository;
    private final RestaurantRepository restaurantRepository;
    private final MenuItemMapper menuItemMapper;

    @Transactional
    public MenuItemResponseDto createItem(UUID restaurantId, MenuItemRequestDto dto) {
        validateName(dto.getName(), true);
        boolean hasVariants = dto.getVariants() != null && !dto.getVariants().isEmpty();
        validateBasePrice(dto.getBasePrice(), hasVariants);

        if (dto.getCategoryId() == null) {
            throw new MenuValidationException("categoryId is required");
        }
        MenuCategory category = menuCategoryRepository.findByIdAndRestaurantId(dto.getCategoryId(), restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        Restaurant restaurant = restaurantRepository.getReferenceById(restaurantId);

        MenuItem item = menuItemMapper.toEntity(dto, restaurant, category);
        MenuItem saved = menuItemRepository.save(item);

        return menuItemMapper.toResponseDto(saved);
    }

    // Staff dashboard: active items regardless of `available`
    public List<MenuItemResponseDto> listItemsForStaff(UUID restaurantId, UUID categoryId) {
        List<MenuItem> items = (categoryId != null)
                ? menuItemRepository.findByRestaurantIdAndCategoryIdAndActiveTrueOrderBySortOrderAscNameAscIdAsc(restaurantId, categoryId)
                : menuItemRepository.findByRestaurantIdAndActiveTrueOrderBySortOrderAscNameAscIdAsc(restaurantId);

        return items.stream().map(menuItemMapper::toResponseDto).toList();
    }

    // Guest/public menu: active AND available only — used by PublicMenuController
    public List<MenuItemResponseDto> listItemsForGuest(UUID restaurantId, UUID categoryId) {
        List<MenuItem> items = (categoryId != null)
                ? menuItemRepository.findByRestaurantIdAndCategoryIdAndActiveTrueAndAvailableTrueOrderBySortOrderAscNameAscIdAsc(restaurantId, categoryId)
                : menuItemRepository.findByRestaurantIdAndActiveTrueAndAvailableTrueOrderBySortOrderAscNameAscIdAsc(restaurantId);

        return items.stream().map(menuItemMapper::toResponseDto).toList();
    }

    @Transactional
    public MenuItemResponseDto updateItem(UUID restaurantId, UUID itemId, MenuItemRequestDto dto) {
        MenuItem item = menuItemRepository.findByIdAndRestaurantId(itemId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));

        if (dto.getName() != null) {
            validateName(dto.getName(), false);
        }

        // Determine effective variant state AFTER this update: incoming list if provided,
        // otherwise whatever the item already has — so basePrice rules stay correct either way.
        boolean effectiveHasVariants = dto.getVariants() != null
                ? !dto.getVariants().isEmpty()
                : (item.getVariants() != null && !item.getVariants().isEmpty());

        if (dto.getBasePrice() != null) {
            validateBasePrice(dto.getBasePrice(), effectiveHasVariants);
        } else if (!effectiveHasVariants && item.getBasePrice() == null) {
            throw new MenuValidationException("basePrice is required when the item has no variants");
        }

        MenuCategory newCategory = null;
        if (dto.getCategoryId() != null) {
            newCategory = menuCategoryRepository.findByIdAndRestaurantId(dto.getCategoryId(), restaurantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        }

        menuItemMapper.updateEntity(item, dto, newCategory);
        MenuItem saved = menuItemRepository.save(item);

        return menuItemMapper.toResponseDto(saved);
    }

    @Transactional
    public void deleteItem(UUID restaurantId, UUID itemId) {
        MenuItem item = menuItemRepository.findByIdAndRestaurantId(itemId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));

        item.setActive(false);
        menuItemRepository.save(item);
    }

    // KITCHEN's action
    @Transactional
    public MenuItemResponseDto reportOutOfStock(UUID restaurantId, UUID itemId, UUID reportingStaffId) {
        MenuItem item = menuItemRepository.findByIdAndRestaurantId(itemId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));

        item.setAvailable(false);
        item.setLowStockFlaggedAt(Instant.now());
        item.setFlaggedByStaffId(reportingStaffId);

        MenuItem saved = menuItemRepository.save(item);
        return menuItemMapper.toResponseDto(saved);
    }

    // STORE_KEEPER's alert list
    public List<LowStockAlertResponseDto> listLowStockAlerts(UUID restaurantId) {
        List<MenuItem> flagged = menuItemRepository
                .findByRestaurantIdAndLowStockFlaggedAtIsNotNullOrderByLowStockFlaggedAtAsc(restaurantId);

        return flagged.stream().map(menuItemMapper::toLowStockAlertDto).toList();
    }

    @Transactional
    public MenuItemResponseDto updateAvailability(UUID restaurantId, UUID itemId, MenuItemAvailabilityRequestDto dto) {
        if (dto.getAvailable() == null) {
            throw new MenuValidationException("available is required");
        }

        MenuItem item = menuItemRepository.findByIdAndRestaurantId(itemId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));

        item.setAvailable(dto.getAvailable());
        if (dto.getAvailable()) {
            item.setLowStockFlaggedAt(null);
            item.setFlaggedByStaffId(null);
        }

        MenuItem saved = menuItemRepository.save(item);
        return menuItemMapper.toResponseDto(saved);
    }

    @Transactional
    public MenuItemBulkCreateResponseDto bulkCreate(UUID restaurantId, MenuItemBulkCreateRequestDto request) {
        List<MenuItemRequestDto> itemDtos = request.getItems();
        if (itemDtos == null || itemDtos.isEmpty()) {
            throw new MenuValidationException("items must not be empty");
        }

        Map<String, String> errors = new LinkedHashMap<>();
        Map<UUID, MenuCategory> categoryCache = new HashMap<>();
        Set<String> seenNames = new HashSet<>();

        for (int i = 0; i < itemDtos.size(); i++) {
            MenuItemRequestDto dto = itemDtos.get(i);
            String prefix = "items[" + i + "]";

            // name
            if (dto.getName() == null || dto.getName().trim().isEmpty()) {
                errors.put(prefix + ".name", "Name is required");
            } else if (dto.getName().trim().length() > MAX_NAME_LENGTH) {
                errors.put(prefix + ".name", "Name must be " + MAX_NAME_LENGTH + " characters or fewer");
            } else {
                String normalized = dto.getName().trim().toLowerCase();
                if (!seenNames.add(normalized)) {
                    errors.put(prefix + ".name", "Duplicate name within this batch: \"" + dto.getName().trim() + "\"");
                }
            }

            // basePrice — required only when the item has no variants
            boolean hasVariants = dto.getVariants() != null && !dto.getVariants().isEmpty();
            if (!hasVariants && dto.getBasePrice() == null) {
                errors.put(prefix + ".basePrice", "basePrice is required when the item has no variants");
            } else if (dto.getBasePrice() != null && dto.getBasePrice() < 0) {
                errors.put(prefix + ".basePrice", "basePrice must be zero or greater");
            }

            // categoryId — resolved once per unique id, cached, reused for the save step below
            if (dto.getCategoryId() == null) {
                errors.put(prefix + ".categoryId", "categoryId is required");
            } else {
                MenuCategory category = categoryCache.computeIfAbsent(dto.getCategoryId(),
                        id -> menuCategoryRepository.findByIdAndRestaurantId(id, restaurantId).orElse(null));
                if (category == null) {
                    errors.put(prefix + ".categoryId", "Category not found for this restaurant");
                }
            }
        }

        if (!errors.isEmpty()) {
            throw new MenuValidationException("Bulk create failed — see fieldErrors for details", errors);
        }

        Restaurant restaurant = restaurantRepository.getReferenceById(restaurantId);

        List<MenuItem> toSave = new ArrayList<>();
        for (MenuItemRequestDto dto : itemDtos) {
            MenuCategory category = categoryCache.get(dto.getCategoryId());
            toSave.add(menuItemMapper.toEntity(dto, restaurant, category));
        }

        List<MenuItem> saved = menuItemRepository.saveAll(toSave);
        List<MenuItemResponseDto> responseItems = saved.stream().map(menuItemMapper::toResponseDto).toList();

        return MenuItemBulkCreateResponseDto.builder().items(responseItems).build();
    }

    private void validateName(String name, boolean required) {
        if (name == null || name.trim().isEmpty()) {
            if (required) throw new MenuValidationException("Name is required");
            return;
        }
        if (name.trim().length() > MAX_NAME_LENGTH) {
            throw new MenuValidationException("Name must be " + MAX_NAME_LENGTH + " characters or fewer");
        }
    }

    // basePrice is required only when the item has no variants — priced-by-variant items
    // (e.g. Half/Full plate) legitimately have no flat basePrice.
    private void validateBasePrice(Long basePrice, boolean hasVariants) {
        if (basePrice == null) {
            if (!hasVariants) {
                throw new MenuValidationException("basePrice is required when the item has no variants");
            }
            return;
        }
        if (basePrice < 0) {
            throw new MenuValidationException("basePrice must be zero or greater");
        }
    }
}