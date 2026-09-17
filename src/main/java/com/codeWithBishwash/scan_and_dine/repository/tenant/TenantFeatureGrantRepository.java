package com.codeWithBishwash.scan_and_dine.repository.tenant;

import com.codeWithBishwash.scan_and_dine.entity.tenant.TenantFeatureGrant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantFeatureGrantRepository extends JpaRepository<TenantFeatureGrant, UUID> {
    Optional<TenantFeatureGrant> findByTenantIdAndFeature_FeatureKey(UUID tenantId, String featureKey);
    List<TenantFeatureGrant> findByTenantId(UUID tenantId);
    boolean existsByTenantIdAndFeature_FeatureKeyAndIsEnabledTrue(UUID tenantId, String featureKey);
}