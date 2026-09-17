package com.codeWithBishwash.scan_and_dine.repository.menu;

import com.codeWithBishwash.scan_and_dine.entity.menu.MenuItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MenuItemRepository extends JpaRepository<MenuItem, UUID> {

    Optional<MenuItem> findByIdAndRestaurantId(UUID id, UUID restaurantId);

    // Eagerly fetch item with variants and add-on groups to avoid N+1 queries during menu rendering
    @Query("SELECT DISTINCT m FROM MenuItem m LEFT JOIN FETCH m.variants LEFT JOIN FETCH m.addOnGroups g LEFT JOIN FETCH g.options WHERE m.id = :id AND m.restaurant.id = :restaurantId")
    Optional<MenuItem> findByIdAndRestaurantIdWithDetails(@Param("id") UUID id, @Param("restaurantId") UUID restaurantId);

    // Staff dashboard: active items regardless of available
    List<MenuItem> findByRestaurantIdAndActiveTrueOrderBySortOrderAscNameAscIdAsc(UUID restaurantId);

    List<MenuItem> findByRestaurantIdAndCategoryIdAndActiveTrueOrderBySortOrderAscNameAscIdAsc(UUID restaurantId, UUID categoryId);

    // Guest/public menu: active AND available only
    List<MenuItem> findByRestaurantIdAndActiveTrueAndAvailableTrueOrderBySortOrderAscNameAscIdAsc(UUID restaurantId);

    List<MenuItem> findByRestaurantIdAndCategoryIdAndActiveTrueAndAvailableTrueOrderBySortOrderAscNameAscIdAsc(UUID restaurantId, UUID categoryId);

    boolean existsByCategoryIdAndActiveTrue(UUID categoryId);

    // Used for MenuCategoryResponseDto.itemCount
    long countByCategoryIdAndActiveTrue(UUID categoryId);

    List<MenuItem> findByCategoryIdAndActiveTrue(UUID categoryId);

    // Fetch items currently flagged for low stock alert
    List<MenuItem> findByRestaurantIdAndLowStockFlaggedAtIsNotNullOrderByLowStockFlaggedAtAsc(UUID restaurantId);
}