package com.codeWithBishwash.scan_and_dine.websocket;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;

import java.util.Map;
import java.util.Set;

public class TopicAccessPolicy {

    private static final Map<StaffRole, Set<String>> ALLOWED = Map.of(
            StaffRole.OWNER,        Set.of("kitchen", "tables", "orders", "guest-requests"),
            StaffRole.MANAGER,      Set.of("kitchen", "tables", "orders", "guest-requests"),
            StaffRole.WAITER,       Set.of("kitchen", "tables", "orders", "guest-requests"),
            StaffRole.KITCHEN,      Set.of("kitchen"),
            StaffRole.FINANCE,      Set.of("orders"),
            StaffRole.STORE_KEEPER, Set.of(),
            StaffRole.VIEWER,       Set.of("kitchen", "tables", "orders", "guest-requests")
    );

    // destination looks like /topic/restaurants/{restaurantId}/kitchen
    public static boolean canSubscribe(StaffRole role, String destination) {
        String topicKey = destination.substring(destination.lastIndexOf('/') + 1);
        return ALLOWED.getOrDefault(role, Set.of()).contains(topicKey);
    }
}