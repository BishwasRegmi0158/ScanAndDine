package com.codeWithBishwash.scan_and_dine.repository.tenant;

import com.codeWithBishwash.scan_and_dine.entity.tenant.TenantSubscription;
import com.codeWithBishwash.scan_and_dine.enums.tenant.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantSubscriptionRepository extends JpaRepository<TenantSubscription, UUID> {
    Optional<TenantSubscription> findByTenantIdAndStatus(UUID tenantId, SubscriptionStatus status);
    List<TenantSubscription> findByExpiresAtBetween(LocalDateTime from, LocalDateTime to);
    List<TenantSubscription> findByStatus(SubscriptionStatus status);
}