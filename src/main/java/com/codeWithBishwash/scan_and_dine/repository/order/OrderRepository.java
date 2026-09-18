package com.codeWithBishwash.scan_and_dine.repository.order;

import com.codeWithBishwash.scan_and_dine.entity.order.Order;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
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

    @Query("SELECT o FROM Order o WHERE o.table.id = :tableId " +
            "AND o.status NOT IN (com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus.COMPLETED, " +
            "com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus.CANCELLED)")
    Optional<Order> findMergeableOrderForTable(@Param("tableId") UUID tableId);

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items WHERE o.id = :orderId")
    Optional<Order> findByIdWithItems(@Param("orderId") UUID orderId);

    List<Order> findByRestaurantIdAndStatusInOrderByPlacedAtDesc(UUID restaurantId, List<OrderStatus> statuses);

    List<Order> findByRestaurantIdAndPendingAddonKotTrue(UUID restaurantId);

    long countByRestaurant_IdAndPlacedAtBetween(UUID restaurantId, Instant start, Instant end);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") UUID id);

    @Query("SELECT o FROM Order o WHERE o.restaurant.id = :restaurantId " +
            "AND (:tableId IS NULL OR o.table.id = :tableId) " +
            "AND (:status IS NULL OR o.status = :status) " +
            "ORDER BY o.placedAt DESC")
    List<Order> findByRestaurantIdAndTableIdAndStatus(
            @Param("restaurantId") UUID restaurantId,
            @Param("tableId") UUID tableId,
            @Param("status") OrderStatus status);
}