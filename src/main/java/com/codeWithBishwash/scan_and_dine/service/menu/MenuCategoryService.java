package com.codeWithBishwash.scan_and_dine.service.menu;

import com.codeWithBishwash.scan_and_dine.dto.menu.MenuCategoryRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.menu.MenuCategoryResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.menu.MenuCategory;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.menu.MenuItem;
import com.codeWithBishwash.scan_and_dine.exception.InvalidStaffOperationException;
import com.codeWithBishwash.scan_and_dine.exception.MenuValidationException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.menu.MenuCategoryMapper;
import com.codeWithBishwash.scan_and_dine.repository.menu.MenuCategoryRepository;
import com.codeWithBishwash.scan_and_dine.repository.menu.MenuItemRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MenuCategoryService {

    private static final int MAX_NAME_LENGTH = 120;

    private final MenuCategoryRepository menuCategoryRepository;
    private final MenuItemRepository menuItemRepository;
    private final RestaurantRepository restaurantRepository;
    private final MenuCategoryMapper menuCategoryMapper;

    @Transactional
    public MenuCategoryResponseDto createCategory(UUID restaurantId, MenuCategoryRequestDto dto) {
        validateName(dto.getName(), true);

        MenuCategory parentCategory = resolveAndValidateParent(restaurantId, dto.getParentCategoryId());

        Restaurant restaurant = restaurantRepository.getReferenceById(restaurantId);

        MenuCategory category = menuCategoryMapper.toEntity(dto, restaurant, parentCategory);
        MenuCategory saved = menuCategoryRepository.save(category);

        return buildResponse(saved);
    }

    public List<MenuCategoryResponseDto> listCategories(UUID restaurantId, boolean includeInactive) {
        List<MenuCategory> categories = includeInactive
                ? menuCategoryRepository.findByRestaurantIdOrderBySortOrderAscNameAscIdAsc(restaurantId)
                : menuCategoryRepository.findByRestaurantIdAndActiveTrueOrderBySortOrderAscNameAscIdAsc(restaurantId);

        return categories.stream()
                .map(this::buildResponse)
                .toList();
    }

    @Transactional
    public MenuCategoryResponseDto updateCategory(UUID restaurantId, UUID categoryId, MenuCategoryRequestDto dto) {
        MenuCategory category = menuCategoryRepository.findByIdAndRestaurantId(categoryId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        if (dto.getName() != null) {
            validateName(dto.getName(), false);
        }

        // Blocks changing prepStation while the category still has active items —
        // prevents silently rerouting live kitchen/bar tickets to a different station.
        if (dto.getPrepStation() != null && !dto.getPrepStation().equals(category.getPrepStation())) {
            boolean hasActiveItemsForStation = menuItemRepository.existsByCategoryIdAndActiveTrue(category.getId());
            if (hasActiveItemsForStation) {
                throw new InvalidStaffOperationException(
                        "Cannot change prepStation for \"" + category.getName() + "\" while it still has active items — deactivate them first");
            }
        }

        boolean deactivating = Boolean.FALSE.equals(dto.getActive()) && Boolean.TRUE.equals(category.getActive());
        if (deactivating) {
            guardNotEmpty(category);
        }

        MenuCategory resolvedParent = null;
        if (dto.getParentCategoryId() != null) {
            if (dto.getParentCategoryId().equals(category.getId())) {
                throw new MenuValidationException("A category cannot be its own parent");
            }
            resolvedParent = resolveAndValidateParent(restaurantId, dto.getParentCategoryId());
        }

        menuCategoryMapper.updateEntity(category, dto, resolvedParent);
        MenuCategory saved = menuCategoryRepository.save(category);

        return buildResponse(saved);
    }

    @Transactional
    public void deleteCategory(UUID restaurantId, UUID categoryId) {
        MenuCategory category = menuCategoryRepository.findByIdAndRestaurantId(categoryId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        guardNotEmpty(category);

        category.setActive(false);
        menuCategoryRepository.save(category);
    }

    @Transactional
    public int deactivateAllItemsInCategory(UUID restaurantId, UUID categoryId) {
        MenuCategory category = menuCategoryRepository.findByIdAndRestaurantId(categoryId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        List<MenuItem> activeItems = menuItemRepository.findByCategoryIdAndActiveTrue(category.getId());

        activeItems.forEach(item -> item.setActive(false));
        menuItemRepository.saveAll(activeItems);

        return activeItems.size();
    }

    // Enforces the 2-level cap: a category can only become a child of a TOP-LEVEL category.
    // Nesting under a category that already has a parent is rejected.
    private MenuCategory resolveAndValidateParent(UUID restaurantId, UUID parentCategoryId) {
        if (parentCategoryId == null) {
            return null;
        }
        MenuCategory parent = menuCategoryRepository.findByIdAndRestaurantId(parentCategoryId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Parent category not found"));

        if (parent.getParentCategory() != null) {
            throw new MenuValidationException("Cannot nest a category under a subcategory — only 2 levels are allowed");
        }
        return parent;
    }

    // Blocks deactivation while the category still has active items OR active subcategories underneath
    private void guardNotEmpty(MenuCategory category) {
        boolean hasActiveItems = menuItemRepository.existsByCategoryIdAndActiveTrue(category.getId());
        boolean hasActiveSubCategories = category.getSubCategories() != null
                && category.getSubCategories().stream().anyMatch(MenuCategory::getActive);

        if (hasActiveItems || hasActiveSubCategories) {
            throw new InvalidStaffOperationException(
                    "Cannot deactivate category \"" + category.getName() + "\" while it still has active items or subcategories — reassign or deactivate them first"
            );
        }
    }

    private void validateName(String name, boolean required) {
        if (name == null || name.trim().isEmpty()) {
            if (required) {
                throw new MenuValidationException("Category name is required");
            }
            return;
        }
        if (name.trim().length() > MAX_NAME_LENGTH) {
            throw new MenuValidationException("Category name must be " + MAX_NAME_LENGTH + " characters or fewer");
        }
    }

    // Builds the response with REAL item counts at every level (category + each subcategory),
    // instead of hardcoding 0 for nested subcategories.
    private MenuCategoryResponseDto buildResponse(MenuCategory category) {
        Map<UUID, Long> itemCounts = new HashMap<>();
        itemCounts.put(category.getId(), menuItemRepository.countByCategoryIdAndActiveTrue(category.getId()));

        if (category.getSubCategories() != null) {
            category.getSubCategories().forEach(sub ->
                    itemCounts.put(sub.getId(), menuItemRepository.countByCategoryIdAndActiveTrue(sub.getId())));
        }

        long itemCount = itemCounts.get(category.getId());
        return menuCategoryMapper.toResponseDto(category, itemCount, itemCounts);
    }
}