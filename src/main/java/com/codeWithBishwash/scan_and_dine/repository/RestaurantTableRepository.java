package com.codeWithBishwash.scan_and_dine.repository;

import com.codeWithBishwash.scan_and_dine.entity.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.TableZone;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, UUID> {

    List<RestaurantTable> findByRestaurantIdAndZoneAndIsActiveTrue(UUID restaurantId, TableZone zone);

    List<RestaurantTable> findByRestaurantIdAndIsActiveTrue(UUID restaurantId);

    Optional<RestaurantTable> findByIdAndRestaurantId(UUID id, UUID restaurantId);

    Optional<RestaurantTable> findByQrToken(String qrToken);

    boolean existsByRestaurantIdAndTableNumber(UUID restaurantId, String tableNumber);
}
