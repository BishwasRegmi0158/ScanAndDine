package com.codeWithBishwash.scan_and_dine.repository;

import com.codeWithBishwash.scan_and_dine.entity.MenuItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MenuItemRepository extends JpaRepository<MenuItem, UUID> {

    Optional<MenuItem> findByIdAndRestaurantId(UUID id, UUID restaurantId);

    // Staff dashboard: active items regardless of available

    List<MenuItem> findByRestaurantIdAndActiveTrueOrderBySortOrderAscNameAscIdAsc(UUID restaurantId);

    List<MenuItem> findByRestaurantIdAndCategoryIdAndActiveTrueOrderBySortOrderAscNameAscIdAsc(
            UUID restaurantId, UUID categoryId);

    //  Guest/public menu: active AND available only

    List<MenuItem> findByRestaurantIdAndActiveTrueAndAvailableTrueOrderBySortOrderAscNameAscIdAsc(UUID restaurantId);

    List<MenuItem> findByRestaurantIdAndCategoryIdAndActiveTrueAndAvailableTrueOrderBySortOrderAscNameAscIdAsc(
            UUID restaurantId, UUID categoryId);

    boolean existsByCategoryIdAndActiveTrue(UUID categoryId);

    // Used for MenuCategoryResponseDto.itemCount
    long countByCategoryIdAndActiveTrue(UUID categoryId);

    List<MenuItem> findByCategoryIdAndActiveTrue(UUID categoryId);


    List<MenuItem> findByRestaurantIdAndLowStockFlaggedAtIsNotNullOrderByLowStockFlaggedAtAsc(UUID restaurantId);
}