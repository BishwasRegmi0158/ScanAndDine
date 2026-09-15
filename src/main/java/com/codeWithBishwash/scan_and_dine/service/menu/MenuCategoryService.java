package com.codeWithBishwash.scan_and_dine.service.menu;

import com.codeWithBishwash.scan_and_dine.dto.menu.MenuCategoryRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.menu.MenuCategoryResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.MenuCategory;
import com.codeWithBishwash.scan_and_dine.entity.MenuItem;
import com.codeWithBishwash.scan_and_dine.entity.Restaurant;
import com.codeWithBishwash.scan_and_dine.exception.InvalidStaffOperationException;
import com.codeWithBishwash.scan_and_dine.exception.MenuValidationException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.MenuCategoryMapper;
import com.codeWithBishwash.scan_and_dine.repository.MenuCategoryRepository;
import com.codeWithBishwash.scan_and_dine.repository.MenuItemRepository;
import com.codeWithBishwash.scan_and_dine.repository.RestaurantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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


        // " getReferenceById " its already decleared by the JpaRepository

        Restaurant restaurant = restaurantRepository.getReferenceById(restaurantId);

        MenuCategory category = menuCategoryMapper.toEntity(dto, restaurant);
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

        boolean deactivating = Boolean.FALSE.equals(dto.getActive()) && Boolean.TRUE.equals(category.getActive());
        if (deactivating) {
            guardNotEmpty(category);
        }

        menuCategoryMapper.updateEntity(category, dto);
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

    // Bulk-deactivates every active item under this category — the deliberate, visible

    @Transactional
    public int deactivateAllItemsInCategory(UUID restaurantId, UUID categoryId) {
        MenuCategory category = menuCategoryRepository.findByIdAndRestaurantId(categoryId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        List<MenuItem> activeItems = menuItemRepository.findByCategoryIdAndActiveTrue(category.getId());

        activeItems.forEach(item -> item.setActive(false));
        menuItemRepository.saveAll(activeItems);

        return activeItems.size();
    }

    private void guardNotEmpty(MenuCategory category) {
        if (menuItemRepository.existsByCategoryIdAndActiveTrue(category.getId())) {
            throw new InvalidStaffOperationException(
                    "Cannot deactivate category \"" + category.getName() + "\" while it still has active items — reassign or deactivate them first"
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

    private MenuCategoryResponseDto buildResponse(MenuCategory category) {
        long itemCount = menuItemRepository.countByCategoryIdAndActiveTrue(category.getId());
        return menuCategoryMapper.toResponseDto(category, itemCount);
    }
}