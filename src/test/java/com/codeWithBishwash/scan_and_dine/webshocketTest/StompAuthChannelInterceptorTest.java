package com.codeWithBishwash.scan_and_dine.webshocketTest;

import com.codeWithBishwash.scan_and_dine.utils.JwtService;
import com.codeWithBishwash.scan_and_dine.websocket.StompAuthChannelInterceptor;
import com.codeWithBishwash.scan_and_dine.websocket.StompPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StompAuthChannelInterceptorTest {

    @Mock
    private JwtService jwtService;

    private StompAuthChannelInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new StompAuthChannelInterceptor(jwtService);
    }

    private Message<byte[]> connectMessage(String authHeader) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setLeaveMutable(true);
        if (authHeader != null) {
            accessor.setNativeHeader("Authorization", authHeader);
        }
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private Message<byte[]> subscribeMessage(StompPrincipal principal, String destination) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setLeaveMutable(true);
        accessor.setDestination(destination);
        accessor.setUser(principal);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    @SuppressWarnings("unchecked")
    private void stubValidToken(String type, String email, UUID restaurantId, String role, String staffId) {
        when(jwtService.extractClaim(eq("token"), any(Function.class)))
                .thenAnswer(inv -> {
                    Function<Object, Object> fn = inv.getArgument(1);
                    // claims.get("type", String.class) and claims.get("staffId", String.class)
                    // handled generically below via separate stub branches in each test
                    return null;
                });
    }

    @Test
    void connectRejectsMissingAuthHeader() {
        Message<byte[]> message = connectMessage(null);
        MessagingException ex = assertThrows(MessagingException.class,
                () -> interceptor.preSend(message, null));
        assertTrue(ex.getMessage().contains("Missing or malformed"));
    }

    @Test
    void connectRejectsMalformedAuthHeader() {
        Message<byte[]> message = connectMessage("Token abc123");
        assertThrows(MessagingException.class, () -> interceptor.preSend(message, null));
    }

    @Test
    @SuppressWarnings("unchecked")
    void connectRejectsNonStaffTokenType() {
        when(jwtService.extractClaim(eq("sometoken"), any(Function.class))).thenReturn("GUEST");

        Message<byte[]> message = connectMessage("Bearer sometoken");
        MessagingException ex = assertThrows(MessagingException.class,
                () -> interceptor.preSend(message, null));
        assertTrue(ex.getMessage().contains("Only staff accounts"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void connectRejectsTokenMissingClaims() {
        when(jwtService.extractClaim(eq("sometoken"), any(Function.class))).thenReturn("STAFF");
        when(jwtService.extractEmail("sometoken")).thenReturn(null);

        Message<byte[]> message = connectMessage("Bearer sometoken");
        assertThrows(MessagingException.class, () -> interceptor.preSend(message, null));
    }

    @Test
    @SuppressWarnings("unchecked")
    void connectSetsPrincipalOnValidToken() {
        UUID restaurantId = UUID.randomUUID();
        UUID staffId = UUID.randomUUID();

        when(jwtService.extractClaim(eq("sometoken"), any(Function.class)))
                .thenReturn("STAFF")   // type
                .thenReturn(staffId.toString()); // staffId claim
        when(jwtService.extractEmail("sometoken")).thenReturn("staff@example.com");
        when(jwtService.extractRestaurantId("sometoken")).thenReturn(restaurantId);
        when(jwtService.extractRole("sometoken")).thenReturn("OWNER");

        Message<byte[]> message = connectMessage("Bearer sometoken");
        assertDoesNotThrow(() -> interceptor.preSend(message, null));

        StompHeaderAccessor result = StompHeaderAccessor.wrap(message);
        StompPrincipal principal = (StompPrincipal) result.getUser();
        assertNotNull(principal);
        assertEquals("staff@example.com", principal.name());
        assertEquals(restaurantId, principal.restaurantId());
    }

    @Test
    void subscribeRejectsUnauthenticatedUser() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setLeaveMutable(true);
        accessor.setDestination("/topic/restaurant/abc/orders");
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(MessagingException.class, () -> interceptor.preSend(message, null));
    }

    @Test
    void subscribeRejectsCrossRestaurantTopic() {
        UUID restaurantId = UUID.randomUUID();
        StompPrincipal principal = new StompPrincipal("staff@example.com", UUID.randomUUID(), restaurantId,
                com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole.OWNER);

        Message<byte[]> message = subscribeMessage(principal, "/topic/restaurant/" + UUID.randomUUID() + "/orders");
        MessagingException ex = assertThrows(MessagingException.class,
                () -> interceptor.preSend(message, null));
        assertTrue(ex.getMessage().contains("another restaurant"));
    }

    @Test
    void subscribeRejectsDisallowedRole() {
        UUID restaurantId = UUID.randomUUID();
        StompPrincipal principal = new StompPrincipal("kitchen@example.com", UUID.randomUUID(), restaurantId,
                com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole.KITCHEN);

        Message<byte[]> message = subscribeMessage(principal, "/topic/restaurant/" + restaurantId + "/orders");
        assertThrows(MessagingException.class, () -> interceptor.preSend(message, null));
    }

    @Test
    void subscribeAllowsPermittedRole() {
        UUID restaurantId = UUID.randomUUID();
        StompPrincipal principal = new StompPrincipal("owner@example.com", UUID.randomUUID(), restaurantId,
                com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole.OWNER);

        Message<byte[]> message = subscribeMessage(principal, "/topic/restaurant/" + restaurantId + "/orders");
        assertDoesNotThrow(() -> interceptor.preSend(message, null));
    }
}