package com.codeWithBishwash.scan_and_dine.websocket;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;
import com.codeWithBishwash.scan_and_dine.utils.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) return message;

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            handleConnect(accessor);
        }

        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            handleSubscribe(accessor);
        }

        return message;
    }

    private void handleConnect(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new MessagingException("Missing or malformed Authorization header");
        }
        String token = authHeader.substring(7);

        try {
            String type = jwtService.extractClaim(token, claims -> claims.get("type", String.class));
            if (!"STAFF".equals(type)) {
                throw new MessagingException("Only staff accounts may open a live connection");
            }

            String email = jwtService.extractEmail(token);
            UUID restaurantId = jwtService.extractRestaurantId(token);
            String roleStr = jwtService.extractRole(token);
            String staffIdStr = jwtService.extractClaim(token, claims -> claims.get("staffId", String.class));

            if (email == null || restaurantId == null || roleStr == null || staffIdStr == null) {
                throw new MessagingException("Token missing required claims");
            }

            StaffRole role = StaffRole.valueOf(roleStr);
            UUID staffId = UUID.fromString(staffIdStr);

            accessor.setUser(new StompPrincipal(email, staffId, restaurantId, role));

        } catch (MessagingException e) {
            throw e;
        } catch (Exception e) {
            log.warn("WebSocket auth failed: {}", e.getMessage());
            throw new MessagingException("Invalid or expired token");
        }
    }

    private void handleSubscribe(StompHeaderAccessor accessor) {
        StompPrincipal principal = (StompPrincipal) accessor.getUser();
        String destination = accessor.getDestination();

        if (principal == null || destination == null) {
            throw new MessagingException("Not authenticated");
        }
        if (!destination.contains(principal.restaurantId().toString())) {
            throw new MessagingException("Cannot subscribe to another restaurant's topic");
        }
        if (!TopicAccessPolicy.canSubscribe(principal.role(), destination)) {
            throw new MessagingException("Role " + principal.role() + " is not permitted on " + destination);
        }
    }
}