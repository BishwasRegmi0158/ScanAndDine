package com.codeWithBishwash.scan_and_dine.mapper.websocket;

import com.codeWithBishwash.scan_and_dine.dto.websocket.*;
import com.codeWithBishwash.scan_and_dine.entity.order.Order;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.PrepStation;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class WebSocketMessageMapper {

    // Builds a single station's ticket envelope (order/table context + only that station's items).
    public StationTicketMessageDto toStationTicketMessage(Order order, String eventType,
                                                          PrepStation station, List<OrderItem> stationItems) {
        return StationTicketMessageDto.builder()
                .orderId(order.getId())
                .orderRef(order.getOrderRef())
                .tableLabel(order.getTable() != null ? order.getTable().getTableNumber() : null)
                .eventType(eventType)
                .station(station)
                .items(stationItems.stream().map(this::toKitchenItemDto).toList())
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
    public KitchenItemStatusMessageDto toKitchenItemStatusMessage(OrderItem item) {
        return KitchenItemStatusMessageDto.builder()
                .orderId(item.getOrder().getId())
                .orderItemId(item.getId())
                .itemName(item.getName())
                .kitchenStatus(item.getKitchenStatus())
                .build();
    }

    // Builds an order-level status-change message.
    public OrderStatusMessageDto toOrderStatusMessage(Order order, OrderStatus from, OrderStatus to) {
        return OrderStatusMessageDto.builder()
                .orderId(order.getId())
                .orderRef(order.getOrderRef())
                .tableLabel(order.getTable() != null ? order.getTable().getTableNumber() : null)
                .fromStatus(from)
                .toStatus(to)
                .build();
    }

    // Builds a table status-change message.
    public TableStatusMessageDto toTableStatusMessage(RestaurantTable table) {
        return TableStatusMessageDto.builder()
                .tableId(table.getId())
                .tableNumber(table.getTableNumber())
                .floorLabel(table.getFloor() != null ? table.getFloor().getName() : null)
                .status(table.getStatus())
                .build();
    }
}