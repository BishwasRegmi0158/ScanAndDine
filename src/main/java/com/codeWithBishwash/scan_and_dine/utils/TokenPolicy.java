package com.codeWithBishwash.scan_and_dine.utils;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConfigurationProperties(prefix = "app.token")
@Getter
@Setter
public class TokenPolicy {
    private Duration inviteTtl = Duration.ofDays(7);
    private Duration passwordResetTtl = Duration.ofHours(1);
    private Duration refreshTtl = Duration.ofDays(7);
    private Duration guestAccessTtl = Duration.ofHours(12); // guest's phone token after placing an order
}