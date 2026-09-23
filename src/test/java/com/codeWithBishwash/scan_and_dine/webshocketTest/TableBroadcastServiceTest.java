package com.codeWithBishwash.scan_and_dine.websocket;

import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.mapper.websocket.WebSocketMessageMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TableBroadcastServiceTest {

    @Mock private SimpMessagingTemplate messagingTemplate;
    @Mock private WebSocketMessageMapper messageMapper;
    @InjectMocks private TableBroadcastService tableBroadcastService;

    @Test
    void broadcastTableStatusSendsToRestaurantTablesTopic() {
        UUID restaurantId = UUID.randomUUID();
        Restaurant restaurant = mock(Restaurant.class);
        when(restaurant.getId()).thenReturn(restaurantId);

        RestaurantTable table = mock(RestaurantTable.class);
        when(table.getRestaurant()).thenReturn(restaurant);

        tableBroadcastService.broadcastTableStatus(table);

        verify(messageMapper).toTableStatusMessage(table);
        verify(messagingTemplate).convertAndSend(
                eq("/topic/restaurant/" + restaurantId + "/tables"), nullable(Object.class));
    }
}