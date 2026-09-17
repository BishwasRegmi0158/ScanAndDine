package com.codeWithBishwash.scan_and_dine.repository.tenant;

import com.codeWithBishwash.scan_and_dine.entity.tenant.SubscriptionPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, UUID> {
    Optional<SubscriptionPlan> findByPlanName(String planName);
}