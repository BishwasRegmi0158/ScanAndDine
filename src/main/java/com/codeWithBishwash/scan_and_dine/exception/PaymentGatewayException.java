package com.codeWithBishwash.scan_and_dine.exception;

// Thrown when Khalti (or the network to Khalti) fails. Mapped to 502 Bad Gateway.
public class PaymentGatewayException extends RuntimeException {
    public PaymentGatewayException(String message) {
        super(message);
    }
}