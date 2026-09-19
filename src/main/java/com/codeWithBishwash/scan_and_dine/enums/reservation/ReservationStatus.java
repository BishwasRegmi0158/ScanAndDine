package com.codeWithBishwash.scan_and_dine.enums.reservation;

public enum ReservationStatus {
    PENDING,
    CONFIRMED,
    SEATED,      // Customer arrived; table automatically marked OCCUPIED
    COMPLETED,   // Customer left; table automatically marked AVAILABLE
    CANCELLED,
    NO_SHOW   // Auto-set by scheduler if unseated 30+ min past startTime
}