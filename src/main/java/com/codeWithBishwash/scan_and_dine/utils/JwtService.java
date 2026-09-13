package com.codeWithBishwash.scan_and_dine.utils;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.entity.SuperAdmin;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;
import java.util.function.Function;

@Service
@Slf4j
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms}")
    private long expirationMs;

    @Value("${app.impersonation.expiration-minutes}")
    private long impersonationExpirationMinutes;

    public String generateImpersonationToken(CustomUserDetails userDetails, UUID impersonatingAdminId) {
        return Jwts.builder()
                .subject(userDetails.getUsername())
                .claim("type", "STAFF")
                .claim("staffId", userDetails.getStaffId().toString())
                .claim("restaurantId", userDetails.getRestaurantId().toString())
                .claim("role", userDetails.getStaff().getRole().name())
                .claim("impersonatedBy", impersonatingAdminId.toString())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + impersonationExpirationMinutes * 60 * 1000))
                .signWith(getSigningKey())
                .compact();
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    public String generateToken(CustomUserDetails userDetails) {
        return Jwts.builder()
                .subject(userDetails.getUsername())
                .claim("type", "STAFF")          // ← add this line
                .claim("staffId", userDetails.getStaffId().toString())
                .claim("restaurantId", userDetails.getRestaurantId().toString())
                .claim("role", userDetails.getStaff().getRole().name())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    public String generateAdminToken(SuperAdmin admin) {
        return Jwts.builder()
                .subject(admin.getEmail())
                .claim("type", "ADMIN")
                .claim("adminId", admin.getId().toString())
                .claim("role", admin.getRole().name())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    public boolean isAdminTokenValid(String token) {
        try {
            Claims claims = extractAllClaims(token);
            return !isTokenExpired(claims);
        } catch (ExpiredJwtException e) {
            log.debug("Admin JWT expired: {}", e.getMessage());
            return false;
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Admin JWT validation failed: {}", e.getMessage());
            return false;
        }
    }


    public String extractEmail(String token) {
        return extractClaim(token, Claims::getSubject);
    }


    public UUID extractRestaurantId(String token) {
        try {
            String id = extractClaim(token, claims -> claims.get("restaurantId", String.class));
            return id != null ? UUID.fromString(id) : null;
        } catch (IllegalArgumentException e) {
            log.warn("Invalid restaurantId claim in JWT: {}", e.getMessage());
            return null;
        }
    }

    public String extractRole(String token) {
        return extractClaim(token, claims -> claims.get("role", String.class));
    }

    public <T> T extractClaim(String token, Function<Claims, T> resolver) {
        return resolver.apply(extractAllClaims(token));
    }


    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }


    private boolean isTokenExpired(Claims claims) {
        return claims.getExpiration().before(new Date());
    }

    public boolean isTokenValid(String token, CustomUserDetails userDetails) {
        try {
            Claims claims = extractAllClaims(token); // parsed once
            String email = claims.getSubject();
            return email.equals(userDetails.getUsername()) && !isTokenExpired(claims);
        } catch (ExpiredJwtException e) {
            log.debug("JWT expired: {}", e.getMessage());
            return false;
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("JWT validation failed: {}", e.getMessage());
            return false;
        }
    }
}