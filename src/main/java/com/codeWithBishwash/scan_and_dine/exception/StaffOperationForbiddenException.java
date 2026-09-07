package com.codeWithBishwash.scan_and_dine.exception;

public class StaffOperationForbiddenException extends RuntimeException {
    public StaffOperationForbiddenException(String message) {
        super(message);
    }
}