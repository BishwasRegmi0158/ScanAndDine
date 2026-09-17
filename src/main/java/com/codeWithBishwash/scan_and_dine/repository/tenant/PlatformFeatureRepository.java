package com.codeWithBishwash.scan_and_dine.repository.tenant;

import com.codeWithBishwash.scan_and_dine.entity.tenant.PlatformFeature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PlatformFeatureRepository extends JpaRepository<PlatformFeature, UUID> {
    Optional<PlatformFeature> findByFeatureKey(String featureKey);
}