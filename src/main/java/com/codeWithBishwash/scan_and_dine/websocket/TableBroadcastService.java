package com.codeWithBishwash.scan_and_dine.websocket;

import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.mapper.websocket.WebSocketMessageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TableBroadcastService {

    private final SimpMessagingTemplate messagingTemplate;
    private final WebSocketMessageMapper messageMapper;

    // Sends a table's current status to that restaurant's tables topic.
    public void broadcastTableStatus(RestaurantTable table) {
        messagingTemplate.convertAndSend(
                "/topic/restaurants/" + table.getRestaurant().getId() + "/tables",
                messageMapper.toTableStatusMessage(table)
        );
    }
}