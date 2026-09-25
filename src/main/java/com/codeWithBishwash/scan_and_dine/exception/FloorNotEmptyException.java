package com.codeWithBishwash.scan_and_dine.exception;

public class FloorNotEmptyException extends RuntimeException {
    public FloorNotEmptyException(String message) {
        super(message);
    }
}