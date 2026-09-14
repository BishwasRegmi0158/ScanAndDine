package com.codeWithBishwash.scan_and_dine.exception;

import java.util.Map;

public class MenuValidationException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public MenuValidationException(String message) {
        super(message);
        this.fieldErrors = null;
    }

    public MenuValidationException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors;
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}