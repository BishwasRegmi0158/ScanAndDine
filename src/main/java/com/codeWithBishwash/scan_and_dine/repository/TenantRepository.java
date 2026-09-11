package com.codeWithBishwash.scan_and_dine.repository;

import com.codeWithBishwash.scan_and_dine.entity.Tenant;
import com.codeWithBishwash.scan_and_dine.enums.TenantStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantRepository extends JpaRepository<Tenant, UUID> {
    Optional<Tenant> findBySubdomain(String subdomain);
    boolean existsBySubdomain(String subdomain);
    List<Tenant> findByStatus(TenantStatus status);
    Optional<Tenant> findByRestaurantId(UUID restaurantId); // for the staff-login Tenant.status check
}