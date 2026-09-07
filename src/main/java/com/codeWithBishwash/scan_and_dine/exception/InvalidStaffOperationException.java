package com.codeWithBishwash.scan_and_dine.exception;

public class InvalidStaffOperationException extends RuntimeException {
    public InvalidStaffOperationException(String message) {
        super(message);
    }
}