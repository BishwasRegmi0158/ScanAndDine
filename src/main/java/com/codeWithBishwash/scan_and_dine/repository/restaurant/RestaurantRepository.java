package com.codeWithBishwash.scan_and_dine.repository.restaurant;

import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RestaurantRepository extends JpaRepository<Restaurant, UUID> {
}