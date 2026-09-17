package com.codeWithBishwash.scan_and_dine.repository.order;

import com.codeWithBishwash.scan_and_dine.entity.order.Order;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {

    Optional<Order> findByOrderRef(String orderRef);

    // Addon-merge check: finds a table's order that can still accept new items
    @Query("SELECT o FROM Order o WHERE o.table.id = :tableId " +
            "AND o.status NOT IN (com.codeWithBishwash.scan_and_dine.enums.OrderStatus.COMPLETED, " +
            "com.codeWithBishwash.scan_and_dine.enums.OrderStatus.CANCELLED)")
    Optional<Order> findMergeableOrderForTable(@Param("tableId") UUID tableId);

    // Fetch order with eagerly loaded items to prevent N+1 queries when building OrderResponseDto
    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items WHERE o.id = :orderId")
    Optional<Order> findByIdWithItems(@Param("orderId") UUID orderId);

    // Active order streams for staff/KDS dashboards filtered by specific statuses
    List<Order> findByRestaurantIdAndStatusInOrderByPlacedAtDesc(UUID restaurantId, List<OrderStatus> statuses);

    // Orders waiting for mid-session add-on items to be printed or dispatched to kitchen
    List<Order> findByRestaurantIdAndPendingAddonKotTrue(UUID restaurantId);

    // Used by ReferenceGeneratorService to number today's orders per restaurant
    long countByRestaurant_IdAndPlacedAtBetween(UUID restaurantId, Instant start, Instant end);
}