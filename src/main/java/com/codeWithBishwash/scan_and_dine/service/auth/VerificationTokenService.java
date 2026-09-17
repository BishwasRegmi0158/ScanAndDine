package com.codeWithBishwash.scan_and_dine.service.auth;

import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.entity.auth.VerificationToken;
import com.codeWithBishwash.scan_and_dine.enums.auth.TokenType;
import com.codeWithBishwash.scan_and_dine.exception.InvalidTokenException;
import com.codeWithBishwash.scan_and_dine.repository.auth.VerificationTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class VerificationTokenService {

    private final VerificationTokenRepository tokenRepository;
    private final TokenGeneratorService tokenGeneratorService;


    // creates a new token and return raw token
    @Transactional
    public String issueToken(RestaurantStaff staff, TokenType type, Duration validFor) {
        tokenRepository.invalidateAllUnused(staff.getId(), type);

        String rawToken = tokenGeneratorService.generateRawToken();
        VerificationToken token = VerificationToken.builder()
                .tokenHash(tokenGeneratorService.hashToken(rawToken))
                .type(type)
                .staff(staff)
                .expiresAt(LocalDateTime.now().plus(validFor))
                .build();

        tokenRepository.save(token);
        return rawToken;
    }


    // looks up for token, checks type/expiry/used
    @Transactional(readOnly = true)
    public VerificationToken getValidToken(String rawToken, TokenType expectedType) {
        String hashedToken = tokenGeneratorService.hashToken(rawToken);

        VerificationToken token = tokenRepository.findByTokenHash(hashedToken)
                .orElseThrow(() -> new InvalidTokenException("Invalid or expired token"));

        boolean invalid = token.getType() != expectedType
                || token.isUsed()
                || token.getExpiresAt().isBefore(LocalDateTime.now());

        if (invalid) {
            throw new InvalidTokenException("Invalid or expired token");
        }

        return token;
    }

    // flips the used flag


    @Transactional
    public void markUsed(VerificationToken token) {
        token.setUsed(true);
        tokenRepository.save(token);
        tokenRepository.invalidateAllUnused(token.getStaff().getId(), token.getType());
    }
}