package com.codeWithBishwash.scan_and_dine.repository;

import com.codeWithBishwash.scan_and_dine.entity.MenuCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MenuCategoryRepository extends JpaRepository<MenuCategory, UUID> {

    Optional<MenuCategory> findByIdAndRestaurantId(UUID id, UUID restaurantId);

    // Default staff/guest view — active categories only, tie-break by sortOrder then name then id
    List<MenuCategory> findByRestaurantIdAndActiveTrueOrderBySortOrderAscNameAscIdAsc(UUID restaurantId);

    // Staff view with includeInactive=true — everything, same ordering
    List<MenuCategory> findByRestaurantIdOrderBySortOrderAscNameAscIdAsc(UUID restaurantId);
}