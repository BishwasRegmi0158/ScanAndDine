package com.codeWithBishwash.scan_and_dine.webshocketTest;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;
import com.codeWithBishwash.scan_and_dine.websocket.StompPrincipal;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StompPrincipalTest {

    @Test
    void getNameReturnsEmail() {
        UUID staffId = UUID.randomUUID();
        UUID restaurantId = UUID.randomUUID();
        StompPrincipal principal = new StompPrincipal("staff@example.com", staffId, restaurantId, StaffRole.OWNER);

        assertEquals("staff@example.com", principal.getName());
        assertEquals(staffId, principal.staffId());
        assertEquals(restaurantId, principal.restaurantId());
        assertEquals(StaffRole.OWNER, principal.role());
    }
}