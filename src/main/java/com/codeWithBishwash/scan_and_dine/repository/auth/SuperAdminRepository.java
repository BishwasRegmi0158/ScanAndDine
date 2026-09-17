package com.codeWithBishwash.scan_and_dine.repository.auth;

import com.codeWithBishwash.scan_and_dine.entity.auth.SuperAdmin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SuperAdminRepository extends JpaRepository<SuperAdmin, UUID> {
    Optional<SuperAdmin> findByEmail(String email);
    Optional<SuperAdmin> findByEmailAndIsActiveTrue(String email);
}