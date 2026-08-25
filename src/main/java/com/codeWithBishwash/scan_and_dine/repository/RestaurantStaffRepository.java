package com.codeWithBishwash.scan_and_dine.repository;

import com.codeWithBishwash.scan_and_dine.entity.RestaurantStaff;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RestaurantStaffRepository extends JpaRepository<RestaurantStaff, UUID> {
    Optional<RestaurantStaff> findByEmail(String email);
    boolean existsByEmail(String email);
}