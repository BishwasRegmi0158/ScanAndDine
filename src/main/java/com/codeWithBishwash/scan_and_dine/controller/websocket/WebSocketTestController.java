package com.codeWithBishwash.scan_and_dine.controller.websocket;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class WebSocketTestController {
    

    private final SimpMessagingTemplate messagingTemplate;

    // Client sends a STOMP message to /app/ping/{restaurantId}; this echoes "pong" back
    // on /topic/restaurant/{restaurantId}/orders — purely for verifying the broker pipe works.
    @MessageMapping("/ping/{restaurantId}")
    public void ping(@org.springframework.messaging.handler.annotation.DestinationVariable String restaurantId) {
        messagingTemplate.convertAndSend(
                "/topic/restaurant/" + restaurantId + "/orders",
                "pong from server");
    }
}