package com.codeWithBishwash.scan_and_dine.repository.restaurant;

import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RestaurantSettingsRepository extends JpaRepository<RestaurantSettings, UUID> {
    // id == restaurant_id (@MapsId), so findById(restaurantId) already works out of the box.
}