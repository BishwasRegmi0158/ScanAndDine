package com.codeWithBishwash.scan_and_dine.repository;

import com.codeWithBishwash.scan_and_dine.entity.Restaurant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RestaurantRepository extends JpaRepository<Restaurant, UUID> {
}