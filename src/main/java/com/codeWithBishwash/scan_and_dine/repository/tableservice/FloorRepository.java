package com.codeWithBishwash.scan_and_dine.repository.tableservice;

import com.codeWithBishwash.scan_and_dine.entity.tableservice.Floor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FloorRepository extends JpaRepository<Floor, UUID> {

    Optional<Floor> findByIdAndRestaurantId(UUID id, UUID restaurantId);

    List<Floor> findByRestaurantIdAndIsActiveTrue(UUID restaurantId);

    List<Floor> findByRestaurantId(UUID restaurantId); // staff view with includeInactive
}