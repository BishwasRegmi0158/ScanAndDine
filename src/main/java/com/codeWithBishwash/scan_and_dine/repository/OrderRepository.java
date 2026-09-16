package com.codeWithBishwash.scan_and_dine.repository;

import com.codeWithBishwash.scan_and_dine.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    // Addon-merge check : finds a table's order that can still accept new items

    @Query("SELECT o FROM Order o WHERE o.table.id = :tableId " +
            "AND o.status NOT IN (com.codeWithBishwash.scan_and_dine.enums.OrderStatus.COMPLETED, " +
            "com.codeWithBishwash.scan_and_dine.enums.OrderStatus.CANCELLED)")
    Optional<Order> findMergeableOrderForTable(@Param("tableId") UUID tableId);

    // Used by ReferenceGeneratorService to number today's orders per restaurant.
    long countByRestaurant_IdAndPlacedAtBetween(UUID restaurantId, Instant start, Instant end);
}