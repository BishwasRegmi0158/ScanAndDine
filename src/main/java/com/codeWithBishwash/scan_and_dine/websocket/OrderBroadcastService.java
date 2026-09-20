package com.codeWithBishwash.scan_and_dine.websocket;

import com.codeWithBishwash.scan_and_dine.entity.order.Order;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.PrepStation;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus;
import com.codeWithBishwash.scan_and_dine.mapper.websocket.WebSocketMessageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderBroadcastService {

    private final SimpMessagingTemplate messagingTemplate;
    private final WebSocketMessageMapper messageMapper;

    public void broadcastNewOrder(Order order) {
        broadcastByStation(order, "NEW", order.getItems());
    }

    public void broadcastAddonOrder(Order order, List<OrderItem> newItems) {
        broadcastByStation(order, "ADDON", newItems);
    }

    public void broadcastOrderCancelledToStations(Order order) {
        broadcastByStation(order, "CANCELLED", order.getItems());
    }

    private void broadcastByStation(Order order, String eventType, List<OrderItem> items) {
        Map<PrepStation, List<OrderItem>> byStation = items.stream()
                .collect(Collectors.groupingBy(i -> i.getMenuItem().getCategory().getPrepStation()));

        UUID restaurantId = order.getRestaurant().getId();

        byStation.forEach((station, stationItems) ->
                messagingTemplate.convertAndSend(
                        stationTopic(restaurantId, station),
                        messageMapper.toStationTicketMessage(order, eventType, station, stationItems)));
    }

    public void broadcastItemStatusChange(OrderItem item) {
        UUID restaurantId = item.getOrder().getRestaurant().getId();
        PrepStation station = item.getMenuItem().getCategory().getPrepStation();
        messagingTemplate.convertAndSend(stationTopic(restaurantId, station),
                messageMapper.toKitchenItemStatusMessage(item));
    }

    public void broadcastOrderStatusChange(Order order, OrderStatus from, OrderStatus to) {
        messagingTemplate.convertAndSend(ordersTopic(order.getRestaurant().getId()),
                messageMapper.toOrderStatusMessage(order, from, to));
    }

    private String stationTopic(UUID restaurantId, PrepStation station) {
        return "/topic/restaurant/" + restaurantId + "/station/" + station.name().toLowerCase();
    }

    private String ordersTopic(UUID restaurantId) {
        return "/topic/restaurant/" + restaurantId + "/orders";
    }
}