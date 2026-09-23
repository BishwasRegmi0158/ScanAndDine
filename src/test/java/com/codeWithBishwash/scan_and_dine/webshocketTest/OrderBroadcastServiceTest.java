package com.codeWithBishwash.scan_and_dine.websocket;

import com.codeWithBishwash.scan_and_dine.entity.order.Order;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.PrepStation;
import com.codeWithBishwash.scan_and_dine.mapper.websocket.WebSocketMessageMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderBroadcastServiceTest {

    @Mock private SimpMessagingTemplate messagingTemplate;
    @Mock private WebSocketMessageMapper messageMapper;
    @InjectMocks private OrderBroadcastService broadcastService;

    private UUID restaurantId;
    private Order order;

    @BeforeEach
    void setUp() {
        restaurantId = UUID.randomUUID();
        Restaurant restaurant = mock(Restaurant.class);
        when(restaurant.getId()).thenReturn(restaurantId);

        order = mock(Order.class);
        when(order.getRestaurant()).thenReturn(restaurant);
    }

    private OrderItem itemForStation(PrepStation station) {
        OrderItem item = mock(OrderItem.class, org.mockito.Answers.RETURNS_DEEP_STUBS);
        when(item.getMenuItem().getCategory().getPrepStation()).thenReturn(station);
        return item;
    }

    @Test
    void broadcastNewOrderGroupsItemsByStationAndSendsOnePerStation() {
        OrderItem kitchenItem = itemForStation(PrepStation.KITCHEN);
        OrderItem barItem = itemForStation(PrepStation.BAR);
        when(order.getItems()).thenReturn(List.of(kitchenItem, barItem));

        broadcastService.broadcastNewOrder(order);

        verify(messagingTemplate).convertAndSend(
                eq("/topic/restaurant/" + restaurantId + "/station/kitchen"), nullable(Object.class));
        verify(messagingTemplate).convertAndSend(
                eq("/topic/restaurant/" + restaurantId + "/station/bar"), nullable(Object.class));
        verify(messageMapper, times(2)).toStationTicketMessage(eq(order), eq("NEW"), any(), anyList());
    }

    @Test
    void broadcastAddonOrderUsesAddonEventType() {
        OrderItem kitchenItem = itemForStation(PrepStation.KITCHEN);
        broadcastService.broadcastAddonOrder(order, List.of(kitchenItem));

        verify(messageMapper).toStationTicketMessage(eq(order), eq("ADDON"), eq(PrepStation.KITCHEN), anyList());
        verify(messagingTemplate).convertAndSend(
                eq("/topic/restaurant/" + restaurantId + "/station/kitchen"), nullable(Object.class));
    }

    @Test
    void broadcastOrderCancelledUsesCancelledEventType() {
        OrderItem kitchenItem = itemForStation(PrepStation.KITCHEN);
        when(order.getItems()).thenReturn(List.of(kitchenItem));

        broadcastService.broadcastOrderCancelledToStations(order);

        verify(messageMapper).toStationTicketMessage(eq(order), eq("CANCELLED"), eq(PrepStation.KITCHEN), anyList());
    }

    @Test
    void broadcastItemStatusChangeSendsToItemsStation() {
        OrderItem item = mock(OrderItem.class, org.mockito.Answers.RETURNS_DEEP_STUBS);
        when(item.getOrder()).thenReturn(order);
        when(item.getMenuItem().getCategory().getPrepStation()).thenReturn(PrepStation.PASTRY);

        broadcastService.broadcastItemStatusChange(item);

        verify(messagingTemplate).convertAndSend(
                eq("/topic/restaurant/" + restaurantId + "/station/pastry"), nullable(Object.class));
        verify(messageMapper).toKitchenItemStatusMessage(item);
    }

    @Test
    void broadcastOrderStatusChangeSendsToOrdersTopic() {
        broadcastService.broadcastOrderStatusChange(order, OrderStatus.OPEN, OrderStatus.CONFIRMED);

        verify(messagingTemplate).convertAndSend(
                eq("/topic/restaurant/" + restaurantId + "/orders"), nullable(Object.class));
        verify(messageMapper).toOrderStatusMessage(order, OrderStatus.OPEN, OrderStatus.CONFIRMED);
    }
}