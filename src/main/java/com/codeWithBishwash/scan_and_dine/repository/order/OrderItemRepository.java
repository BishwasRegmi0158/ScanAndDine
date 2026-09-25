package com.codeWithBishwash.scan_and_dine.repository.order;

import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import com.codeWithBishwash.scan_and_dine.enums.order.KitchenStatus;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.PrepStation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, UUID> {

    List<OrderItem> findByOrder_Id(UUID orderId);

    // Kitchen Display System (KDS) filter by item status (e.g., QUEUED, IN_PREPARATION)
    List<OrderItem> findByOrder_Restaurant_IdAndKitchenStatus(UUID restaurantId, KitchenStatus kitchenStatus);


    // Fetches all not-yet-finished items for one station, across all active orders, oldest order first.
    @Query("""
        SELECT oi FROM OrderItem oi
        JOIN FETCH oi.order o
        JOIN FETCH oi.menuItem mi
        JOIN FETCH mi.category c
        LEFT JOIN FETCH o.table t
        WHERE o.restaurant.id = :restaurantId
          AND c.prepStation = :station
          AND oi.kitchenStatus IN ('QUEUED', 'PREPARING')
          AND o.status NOT IN ('CANCELLED', 'COMPLETED')
        ORDER BY o.placedAt ASC
    """)
    List<OrderItem> findActiveStationItems(
            @Param("restaurantId") UUID restaurantId,
            @Param("station") PrepStation station);
}