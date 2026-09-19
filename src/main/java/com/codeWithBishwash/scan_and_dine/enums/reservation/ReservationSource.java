package com.codeWithBishwash.scan_and_dine.enums.reservation;

public enum ReservationSource {
    ONLINE,  // customer self-service — starts PENDING, needs staff approval
    STAFF    // staff-entered (phone call or walk-in booking ahead) — starts CONFIRMED
}