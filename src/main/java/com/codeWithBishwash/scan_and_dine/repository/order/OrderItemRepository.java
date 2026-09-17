package com.codeWithBishwash.scan_and_dine.repository.order;

import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import com.codeWithBishwash.scan_and_dine.enums.order.KitchenStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, UUID> {

    List<OrderItem> findByOrder_Id(UUID orderId);

    // Kitchen Display System (KDS) filter by item status (e.g., QUEUED, IN_PREPARATION)
    List<OrderItem> findByOrder_Restaurant_IdAndKitchenStatus(UUID restaurantId, KitchenStatus kitchenStatus);
}