package com.codeWithBishwash.scan_and_dine.utils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class TableQrGenerator {

    @Value("${app.qr.resolve-base-url}")
    private String qrResolveBaseUrl;

    public String generateToken() {
        return UUID.randomUUID().toString();
    }

    public String buildQrCodeUrl(String token) {
        return qrResolveBaseUrl + "/" + token;
    }
}