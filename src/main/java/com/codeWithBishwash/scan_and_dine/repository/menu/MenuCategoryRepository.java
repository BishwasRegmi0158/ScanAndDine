package com.codeWithBishwash.scan_and_dine.repository.menu;

import com.codeWithBishwash.scan_and_dine.entity.menu.MenuCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MenuCategoryRepository extends JpaRepository<MenuCategory, UUID> {

    Optional<MenuCategory> findByIdAndRestaurantId(UUID id, UUID restaurantId);

    // Root categories view (parentCategory is null) - active only
    List<MenuCategory> findByRestaurantIdAndParentCategoryIsNullAndActiveTrueOrderBySortOrderAscNameAscIdAsc(UUID restaurantId);

    // Default staff/guest view — active categories only, tie-break by sortOrder then name then id
    List<MenuCategory> findByRestaurantIdAndActiveTrueOrderBySortOrderAscNameAscIdAsc(UUID restaurantId);

    // Staff view with includeInactive=true — everything, same ordering
    List<MenuCategory> findByRestaurantIdOrderBySortOrderAscNameAscIdAsc(UUID restaurantId);

    // Count active subcategories under a parent category
    long countByParentCategoryIdAndActiveTrue(UUID parentCategoryId);
}