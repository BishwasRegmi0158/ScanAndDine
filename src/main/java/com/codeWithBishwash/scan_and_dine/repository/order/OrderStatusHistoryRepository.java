package com.codeWithBishwash.scan_and_dine.repository.order;

import com.codeWithBishwash.scan_and_dine.entity.order.OrderStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, UUID> {


    List<OrderStatusHistory> findByOrderIdOrderByChangedAtAsc(UUID orderId);
}