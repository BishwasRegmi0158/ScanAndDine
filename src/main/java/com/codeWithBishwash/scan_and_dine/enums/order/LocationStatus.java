package com.codeWithBishwash.scan_and_dine.enums.order;

public enum LocationStatus {
    INSIDE,     // within the restaurant's configured radius
    OUTSIDE,    // outside the radius — likely ordering remotely
    UNKNOWN     // guest denied location permission
}