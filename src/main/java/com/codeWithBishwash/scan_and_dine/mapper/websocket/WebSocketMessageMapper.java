package com.codeWithBishwash.scan_and_dine.mapper.websocket;

import com.codeWithBishwash.scan_and_dine.dto.websocket.*;
import com.codeWithBishwash.scan_and_dine.entity.order.Order;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class WebSocketMessageMapper {

    // Builds the kitchen-facing envelope (order + table context + item list) for NEW or ADDON events.
    public KitchenOrderMessage toKitchenOrderMessage(Order order, String eventType, List<OrderItem> items) {
        return KitchenOrderMessage.builder()
                .orderId(order.getId())
                .orderRef(order.getOrderRef())
                .tableLabel(order.getTable() != null ? order.getTable().getLabel() : null)
                .eventType(eventType)
                .items(items.stream().map(this::toKitchenItemDto).toList())
                .build();
    }

    // Builds a single kitchen ticket line from an OrderItem.
    public KitchenItemDto toKitchenItemDto(OrderItem item) {
        return KitchenItemDto.builder()
                .orderItemId(item.getId())
                .name(item.getName())
                .variantName(item.getVariantName())
                .qty(item.getQty())
                .kitchenStatus(item.getKitchenStatus())
                .build();
    }

    // Builds a single item's kitchen-status update message.
    public KitchenItemStatusMessage toKitchenItemStatusMessage(OrderItem item) {
        return KitchenItemStatusMessage.builder()
                .orderId(item.getOrder().getId())
                .orderItemId(item.getId())
                .itemName(item.getName())
                .kitchenStatus(item.getKitchenStatus())
                .build();
    }

    // Builds an order-level status-change message.
    public OrderStatusMessage toOrderStatusMessage(Order order, OrderStatus from, OrderStatus to) {
        return OrderStatusMessage.builder()
                .orderId(order.getId())
                .orderRef(order.getOrderRef())
                .tableLabel(order.getTable() != null ? order.getTable().getLabel() : null)
                .fromStatus(from)
                .toStatus(to)
                .build();
    }

    // Builds a table status-change message.
    public TableStatusMessage toTableStatusMessage(RestaurantTable table) {
        return TableStatusMessage.builder()
                .tableId(table.getId())
                .tableNumber(table.getTableNumber())
                .floorLabel(table.getFloor() != null ? table.getFloor().getName() : null)
                .status(table.getStatus())
                .build();
    }
}