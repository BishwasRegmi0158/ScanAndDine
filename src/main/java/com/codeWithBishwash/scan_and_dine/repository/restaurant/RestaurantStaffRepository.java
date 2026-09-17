package com.codeWithBishwash.scan_and_dine.repository.restaurant;

import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RestaurantStaffRepository extends JpaRepository<RestaurantStaff, UUID> {
    Optional<RestaurantStaff> findByEmail(String email);
    boolean existsByEmail(String email);
    List<RestaurantStaff> findByRestaurantId(UUID restaurantId);
    Optional<RestaurantStaff> findByIdAndRestaurantId(UUID id, UUID restaurantId);
    Optional<RestaurantStaff> findFirstByRestaurantIdAndRoleAndStatus(UUID restaurantId, StaffRole role, StaffStatus status);
    Optional<RestaurantStaff> findByIdAndRestaurantIdAndStatus(UUID staffId, UUID restaurantId, StaffStatus status);
}