package com.codeWithBishwash.scan_and_dine.webshocketTest;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;
import com.codeWithBishwash.scan_and_dine.websocket.TopicAccessPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

class TopicAccessPolicyTest {

    @Test
    void waiterCanSubscribeToOrdersTopic() {
        assertTrue(TopicAccessPolicy.canSubscribe(StaffRole.WAITER, "/topic/restaurant/abc/orders"));
    }

    @Test
    void kitchenCannotSubscribeToOrdersTopic() {
        assertFalse(TopicAccessPolicy.canSubscribe(StaffRole.KITCHEN, "/topic/restaurant/abc/orders"));
    }

    @Test
    void financeCanOnlySubscribeToOrders() {
        assertTrue(TopicAccessPolicy.canSubscribe(StaffRole.FINANCE, "/topic/restaurant/abc/orders"));
        assertFalse(TopicAccessPolicy.canSubscribe(StaffRole.FINANCE, "/topic/restaurant/abc/tables"));
        assertFalse(TopicAccessPolicy.canSubscribe(StaffRole.FINANCE, "/topic/restaurant/abc/guest-requests"));
    }

    @Test
    void storeKeeperHasNoTopicAccess() {
        assertFalse(TopicAccessPolicy.canSubscribe(StaffRole.STORE_KEEPER, "/topic/restaurant/abc/orders"));
        assertFalse(TopicAccessPolicy.canSubscribe(StaffRole.STORE_KEEPER, "/topic/restaurant/abc/station/kitchen"));
    }

    @ParameterizedTest
    @EnumSource(value = StaffRole.class, names = {"OWNER", "MANAGER", "WAITER", "KITCHEN", "VIEWER"})
    void stationAccessAllowedRoles(StaffRole role) {
        assertTrue(TopicAccessPolicy.canSubscribe(role, "/topic/restaurant/abc/station/kitchen"));
    }

    @ParameterizedTest
    @EnumSource(value = StaffRole.class, names = {"FINANCE", "STORE_KEEPER"})
    void stationAccessDeniedRoles(StaffRole role) {
        assertFalse(TopicAccessPolicy.canSubscribe(role, "/topic/restaurant/abc/station/kitchen"));
    }

    @Test
    void unknownTopicKeyDeniedForAllRoles() {
        assertFalse(TopicAccessPolicy.canSubscribe(StaffRole.OWNER, "/topic/restaurant/abc/not-a-real-topic"));
    }
}