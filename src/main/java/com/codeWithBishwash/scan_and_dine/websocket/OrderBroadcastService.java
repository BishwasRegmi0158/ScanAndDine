package com.codeWithBishwash.scan_and_dine.websocket;

import com.codeWithBishwash.scan_and_dine.entity.order.Order;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus;
import com.codeWithBishwash.scan_and_dine.mapper.websocket.WebSocketMessageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderBroadcastService {

    private final SimpMessagingTemplate messagingTemplate;
    private final WebSocketMessageMapper messageMapper;

    // Sends a brand-new order (all its items) to the kitchen topic.
    public void broadcastNewOrder(Order order) {
        messagingTemplate.convertAndSend(kitchenTopic(order.getRestaurant().getId()),
                messageMapper.toKitchenOrderMessage(order, "NEW", order.getItems()));
    }

    // Sends only the newly merged items to the kitchen topic.
    public void broadcastAddonOrder(Order order, List<OrderItem> newItems) {
        messagingTemplate.convertAndSend(kitchenTopic(order.getRestaurant().getId()),
                messageMapper.toKitchenOrderMessage(order, "ADDON", newItems));
    }

    // Sends a single item's kitchen-status change to the kitchen topic.
    public void broadcastItemStatusChange(OrderItem item) {
        UUID restaurantId = item.getOrder().getRestaurant().getId();
        messagingTemplate.convertAndSend(kitchenTopic(restaurantId),
                messageMapper.toKitchenItemStatusMessage(item));
    }

    // Sends an order-level status change to the orders topic.
    public void broadcastOrderStatusChange(Order order, OrderStatus from, OrderStatus to) {
        messagingTemplate.convertAndSend(ordersTopic(order.getRestaurant().getId()),
                messageMapper.toOrderStatusMessage(order, from, to));
    }

    // Builds the per-restaurant kitchen topic path.
    private String kitchenTopic(UUID restaurantId) {
        return "/topic/restaurants/" + restaurantId + "/kitchen";
    }

    // Builds the per-restaurant orders topic path.
    private String ordersTopic(UUID restaurantId) {
        return "/topic/restaurants/" + restaurantId + "/orders";
    }
}