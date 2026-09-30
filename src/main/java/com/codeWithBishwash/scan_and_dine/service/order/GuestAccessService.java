package com.codeWithBishwash.scan_and_dine.service.order;

import com.codeWithBishwash.scan_and_dine.entity.order.OrderGuestAccess;
import com.codeWithBishwash.scan_and_dine.exception.GuestAccessDeniedException;
import com.codeWithBishwash.scan_and_dine.repository.order.OrderGuestAccessRepository;
import com.codeWithBishwash.scan_and_dine.utils.TokenPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GuestAccessService {

    // Fixed by the design, not by the environment: 32 random bytes = 256 bits of entropy.
    private static final int TOKEN_BYTES = 32;
    // A base64url token of 32 bytes is 43 chars; this only rejects absurd input early.
    private static final int MAX_TOKEN_LENGTH = 100;

    private final SecureRandom secureRandom = new SecureRandom();
    private final OrderGuestAccessRepository accessRepository;
    private final TokenPolicy tokenPolicy;

    // Returns the raw token ONCE; only its hash is stored.
    @Transactional
    public String issueToken(UUID orderId) {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        accessRepository.save(OrderGuestAccess.builder()
                .orderId(orderId)
                .tokenHash(hash(rawToken))
                .expiresAt(Instant.now().plus(tokenPolicy.getGuestAccessTtl()))
                .build());
        return rawToken;
    }

    // Token -> the order it belongs to. Same generic error for every failure (no hints to guessers).
    @Transactional(readOnly = true)
    public UUID resolveOrderId(String rawToken) {
        if (rawToken == null || rawToken.isBlank() || rawToken.length() > MAX_TOKEN_LENGTH) {
            throw new GuestAccessDeniedException("Invalid or expired access token");
        }
        OrderGuestAccess access = accessRepository.findByTokenHash(hash(rawToken.trim()))
                .orElseThrow(() -> new GuestAccessDeniedException("Invalid or expired access token"));
        if (access.getExpiresAt().isBefore(Instant.now())) {
            throw new GuestAccessDeniedException("Invalid or expired access token");
        }
        return access.getOrderId();
    }

    private static String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}