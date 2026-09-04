package com.codeWithBishwash.scan_and_dine.config.ratelimit;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "rate-limit")
@Getter
@Setter
public class RateLimitProperties {

    private Map<String, Endpoint> endpoints = new HashMap<>();

    public Endpoint get(String endpointName) {
        Endpoint endpoint = endpoints.get(endpointName);
        if (endpoint == null) {
            throw new IllegalStateException("No rate-limit config found for endpoint: " + endpointName);
        }
        return endpoint;
    }

    @Getter
    @Setter
    public static class Endpoint {
        private int maxAttemptsPerIp;
        private int maxAttemptsPerAccount;
        private int windowMinutes;
    }
}