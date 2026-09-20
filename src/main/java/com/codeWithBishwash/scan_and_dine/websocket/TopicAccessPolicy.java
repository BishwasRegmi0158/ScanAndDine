package com.codeWithBishwash.scan_and_dine.websocket;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;

import java.util.Map;
import java.util.Set;

public class TopicAccessPolicy {

    private static final Map<StaffRole, Set<String>> ALLOWED = Map.of(
            StaffRole.OWNER,        Set.of("tables", "orders", "guest-requests"),
            StaffRole.MANAGER,      Set.of("tables", "orders", "guest-requests"),
            StaffRole.WAITER,       Set.of("tables", "orders", "guest-requests"),
            StaffRole.KITCHEN,      Set.of(),
            StaffRole.FINANCE,      Set.of("orders"),
            StaffRole.STORE_KEEPER, Set.of(),
            StaffRole.VIEWER,       Set.of("tables", "orders", "guest-requests")
    );

    private static final Set<StaffRole> STATION_ACCESS = Set.of(
            StaffRole.OWNER, StaffRole.MANAGER, StaffRole.WAITER, StaffRole.KITCHEN, StaffRole.VIEWER
    );

    public static boolean canSubscribe(StaffRole role, String destination) {
        if (destination.contains("/station/")) {
            return STATION_ACCESS.contains(role);
        }
        String topicKey = destination.substring(destination.lastIndexOf('/') + 1);
        return ALLOWED.getOrDefault(role, Set.of()).contains(topicKey);
    }
}