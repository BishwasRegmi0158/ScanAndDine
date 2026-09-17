package com.codeWithBishwash.scan_and_dine.service.auth;

import com.codeWithBishwash.scan_and_dine.entity.auth.RefreshToken;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffStatus;
import com.codeWithBishwash.scan_and_dine.exception.InvalidTokenException;
import com.codeWithBishwash.scan_and_dine.repository.auth.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final TokenGeneratorService tokenGeneratorService;

    // creates a new refresh token and returns the raw value
    @Transactional
    public String issueRefreshToken(RestaurantStaff staff, Duration validFor) {
        String rawToken = tokenGeneratorService.generateRawToken();

        RefreshToken refreshToken = RefreshToken.builder()
                .tokenHash(tokenGeneratorService.hashToken(rawToken))
                .staff(staff)
                .expiresAt(LocalDateTime.now().plus(validFor))
                .build();

        refreshTokenRepository.save(refreshToken);
        return rawToken;
    }

    // validates the given raw token, revokes it, and issues a fresh replacement
    // returns the new raw refresh token + the current staff (for building a new access token)
    @Transactional
    public RotatedRefreshToken validateAndRotate(String rawToken, Duration validFor) {
        String hashedToken = tokenGeneratorService.hashToken(rawToken);

        RefreshToken existing = refreshTokenRepository.findByTokenHash(hashedToken)
                .orElseThrow(() -> new InvalidTokenException("Invalid or expired refresh token"));

        boolean invalid = existing.isRevoked()
                || existing.getExpiresAt().isBefore(LocalDateTime.now());

        if (invalid) {
            throw new InvalidTokenException("Invalid or expired refresh token");
        }

        RestaurantStaff staff = existing.getStaff();

        if (staff.getStatus() != StaffStatus.ACTIVE) {
            throw new InvalidTokenException("Account is not active");
        }

        existing.setRevoked(true);
        refreshTokenRepository.save(existing);

        String newRawToken = issueRefreshToken(staff, validFor);

        return new RotatedRefreshToken(newRawToken, staff);
    }

    // revokes a single refresh token (logout)
    @Transactional
    public void revokeToken(String rawToken) {
        String hashedToken = tokenGeneratorService.hashToken(rawToken);
        refreshTokenRepository.findByTokenHash(hashedToken)
                .ifPresent(token -> {
                    token.setRevoked(true);
                    refreshTokenRepository.save(token);
                });
    }

    public record RotatedRefreshToken(String rawToken, RestaurantStaff staff) {}
}