package com.codeWithBishwash.scan_and_dine.exception;

// Missing, wrong or expired guest token. Mapped to 401.
public class GuestAccessDeniedException extends RuntimeException {
    public GuestAccessDeniedException(String message) {
        super(message);
    }
}