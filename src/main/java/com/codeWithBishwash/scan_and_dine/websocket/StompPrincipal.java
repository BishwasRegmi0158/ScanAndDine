package com.codeWithBishwash.scan_and_dine.websocket;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;

import java.security.Principal;
import java.util.UUID;

public record StompPrincipal(String name, UUID staffId, UUID restaurantId, StaffRole role) implements Principal {
    @Override
    public String getName() {
        return name;
    }
}