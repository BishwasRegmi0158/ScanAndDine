package com.codeWithBishwash.scan_and_dine.repository.auth;

import com.codeWithBishwash.scan_and_dine.entity.auth.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);
    void deleteByStaffId(UUID staffId);
}