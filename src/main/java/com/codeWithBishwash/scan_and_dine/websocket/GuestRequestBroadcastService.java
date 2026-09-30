package com.codeWithBishwash.scan_and_dine.websocket;

import com.codeWithBishwash.scan_and_dine.dto.TableService.ServiceRequestResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class GuestRequestBroadcastService {

    private final SimpMessagingTemplate messagingTemplate;

    // event is "CREATED", "UPDATED", or "OFF_SITE"; request is the full request as staff see it in the queue.
    public record GuestRequestEvent(String event, ServiceRequestResponseDto request) {}

    public void broadcastCreated(UUID restaurantId, ServiceRequestResponseDto request) {
        send(restaurantId, new GuestRequestEvent("CREATED", request));
    }

    public void broadcastUpdated(UUID restaurantId, ServiceRequestResponseDto request) {
        send(restaurantId, new GuestRequestEvent("UPDATED", request));
    }

    public void broadcastOffSite(UUID restaurantId, ServiceRequestResponseDto request) {
        send(restaurantId, new GuestRequestEvent("OFF_SITE", request));
    }

    // Sends only after the database transaction commits, so staff never get an event for a row
    // that isn't saved yet
    private void send(UUID restaurantId, GuestRequestEvent event) {
        Runnable push = () -> {
            try {
                messagingTemplate.convertAndSend(
                        "/topic/restaurant/" + restaurantId + "/guest-requests", event);
            } catch (Exception e) {
                log.error("Failed to broadcast guest request event {} for restaurant {}",
                        event.event(), restaurantId, e);
            }
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    push.run();
                }
            });
        } else {
            push.run();
        }
    }
}