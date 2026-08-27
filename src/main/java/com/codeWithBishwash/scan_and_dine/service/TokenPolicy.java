package com.codeWithBishwash.scan_and_dine.service;

import java.time.Duration;

public final class TokenPolicy {
    public static final Duration INVITE_TTL = Duration.ofDays(7);
    public static final Duration PASSWORD_RESET_TTL = Duration.ofHours(1);

    private TokenPolicy() {}
}