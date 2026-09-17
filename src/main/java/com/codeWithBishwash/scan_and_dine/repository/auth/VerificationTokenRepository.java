package com.codeWithBishwash.scan_and_dine.repository.auth;

import com.codeWithBishwash.scan_and_dine.entity.auth.VerificationToken;
import com.codeWithBishwash.scan_and_dine.enums.auth.TokenType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface VerificationTokenRepository extends JpaRepository<VerificationToken, UUID> {

    Optional<VerificationToken> findByTokenHash(String tokenHash);
    @Modifying
    @Query("UPDATE VerificationToken t SET t.used = true " +
            "WHERE t.staff.id = :staffId AND t.type = :type AND t.used = false")
    void invalidateAllUnused(@Param("staffId") UUID staffId, @Param("type") TokenType type);
    Optional<VerificationToken> findByStaffIdAndTypeAndUsedFalse(UUID staffId, TokenType type);
}