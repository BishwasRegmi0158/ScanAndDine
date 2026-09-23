package com.codeWithBishwash.scan_and_dine.webshocketTest;

import com.codeWithBishwash.scan_and_dine.dto.websocket.*;
import com.codeWithBishwash.scan_and_dine.entity.order.Order;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.Floor;
import com.codeWithBishwash.scan_and_dine.enums.order.KitchenStatus;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableStatus;
import com.codeWithBishwash.scan_and_dine.mapper.websocket.WebSocketMessageMapper;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class WebSocketMessageMapperTest {

    private final WebSocketMessageMapper mapper = new WebSocketMessageMapper();

    @Test
    void toKitchenItemDtoMapsAllFields() {
        OrderItem item = mock(OrderItem.class);
        UUID itemId = UUID.randomUUID();
        when(item.getId()).thenReturn(itemId);
        when(item.getName()).thenReturn("Chicken Momo");
        when(item.getVariantName()).thenReturn("Spicy");
        when(item.getQty()).thenReturn(2);
        when(item.getKitchenStatus()).thenReturn(KitchenStatus.QUEUED);

        KitchenItemDto dto = mapper.toKitchenItemDto(item);

        assertEquals(itemId, dto.getOrderItemId());
        assertEquals("Chicken Momo", dto.getName());
        assertEquals("Spicy", dto.getVariantName());
        assertEquals(2, dto.getQty());
        assertEquals(KitchenStatus.QUEUED, dto.getKitchenStatus());
    }

    @Test
    void toOrderStatusMessageHandlesNullTable() {
        Order order = mock(Order.class);
        UUID orderId = UUID.randomUUID();
        when(order.getId()).thenReturn(orderId);
        when(order.getOrderRef()).thenReturn("ORD-001");
        when(order.getTable()).thenReturn(null);

        OrderStatusMessageDto dto = mapper.toOrderStatusMessage(order, OrderStatus.OPEN, OrderStatus.CONFIRMED);

        assertEquals(orderId, dto.getOrderId());
        assertEquals("ORD-001", dto.getOrderRef());
        assertEquals(null, dto.getTableLabel());
        assertEquals(OrderStatus.OPEN, dto.getFromStatus());
        assertEquals(OrderStatus.CONFIRMED, dto.getToStatus());
    }

    @Test
    void toOrderStatusMessageIncludesTableLabelWhenPresent() {
        Order order = mock(Order.class);
        RestaurantTable table = mock(RestaurantTable.class);
        when(table.getTableNumber()).thenReturn("T-12");
        when(order.getTable()).thenReturn(table);
        when(order.getOrderRef()).thenReturn("ORD-002");

        OrderStatusMessageDto dto = mapper.toOrderStatusMessage(order, OrderStatus.CONFIRMED, OrderStatus.PREPARING);

        assertEquals("T-12", dto.getTableLabel());
    }

    @Test
    void toTableStatusMessageHandlesNullFloor() {
        RestaurantTable table = mock(RestaurantTable.class);
        UUID tableId = UUID.randomUUID();
        when(table.getId()).thenReturn(tableId);
        when(table.getTableNumber()).thenReturn("T-5");
        when(table.getFloor()).thenReturn(null);
        TableStatus status = TableStatus.values()[0];
        when(table.getStatus()).thenReturn(status);

        TableStatusMessageDto dto = mapper.toTableStatusMessage(table);

        assertEquals(tableId, dto.getTableId());
        assertEquals("T-5", dto.getTableNumber());
        assertEquals(null, dto.getFloorLabel());
        assertEquals(status, dto.getStatus());
    }

    @Test
    void toTableStatusMessageIncludesFloorLabelWhenPresent() {
        RestaurantTable table = mock(RestaurantTable.class);
        Floor floor = mock(Floor.class);
        when(floor.getName()).thenReturn("Ground Floor");
        when(table.getFloor()).thenReturn(floor);

        TableStatusMessageDto dto = mapper.toTableStatusMessage(table);

        assertEquals("Ground Floor", dto.getFloorLabel());
    }
}