package com.codeWithBishwash.scan_and_dine.service;

import com.codeWithBishwash.scan_and_dine.dto.subscription.AssignPlanRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.subscription.ExtendSubscriptionRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.subscription.TenantSubscriptionResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.SubscriptionPlan;
import com.codeWithBishwash.scan_and_dine.entity.Tenant;
import com.codeWithBishwash.scan_and_dine.entity.TenantSubscription;
import com.codeWithBishwash.scan_and_dine.enums.BillingCycle;
import com.codeWithBishwash.scan_and_dine.enums.SubscriptionStatus;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.TenantSubscriptionMapper;
import com.codeWithBishwash.scan_and_dine.repository.SubscriptionPlanRepository;
import com.codeWithBishwash.scan_and_dine.repository.TenantSubscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantSubscriptionService {

    private final TenantSubscriptionRepository tenantSubscriptionRepository;
    private final SubscriptionPlanRepository subscriptionPlanRepository;
    private final TenantSubscriptionMapper tenantSubscriptionMapper;

    @Value("${app.trial.duration-days}")
    private int trialDurationDays;

    @Value("${app.trial.plan-name}")
    private String trialPlanName;

    // called internally by TenantService right after a Tenant is created — no controller endpoint for this
    @Transactional
    public TenantSubscription createTrialSubscription(Tenant tenant) {
        SubscriptionPlan trialPlan = subscriptionPlanRepository.findByPlanName(trialPlanName)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Trial plan '" + trialPlanName + "' not seeded — create it before registering tenants"));

        TenantSubscription subscription = TenantSubscription.builder()
                .tenant(tenant)
                .plan(trialPlan)
                .billingCycle(BillingCycle.MONTHLY) // placeholder — trial isn't actually billed
                .expiresAt(LocalDateTime.now().plusDays(trialDurationDays))
                .status(SubscriptionStatus.ACTIVE)
                .build();

        return tenantSubscriptionRepository.save(subscription);
    }

    @Transactional(readOnly = true)
    public TenantSubscriptionResponseDto getActiveSubscription(UUID tenantId) {
        TenantSubscription subscription = tenantSubscriptionRepository
                .findByTenantIdAndStatus(tenantId, SubscriptionStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("No active subscription for this tenant"));
        return tenantSubscriptionMapper.toResponseDto(subscription);
    }

    // moves a tenant off trial (or their current plan) onto a real paid plan
    @Transactional
    public TenantSubscriptionResponseDto assignPlan(UUID tenantId, AssignPlanRequestDto dto) {
        TenantSubscription current = tenantSubscriptionRepository
                .findByTenantIdAndStatus(tenantId, SubscriptionStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("No active subscription for this tenant"));

        SubscriptionPlan newPlan = subscriptionPlanRepository.findById(dto.getPlanId())
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found"));

        current.setPlan(newPlan);
        current.setBillingCycle(dto.getBillingCycle());
        current.setExpiresAt(dto.getBillingCycle() == BillingCycle.YEARLY
                ? LocalDateTime.now().plusYears(1)
                : LocalDateTime.now().plusMonths(1));

        TenantSubscription saved = tenantSubscriptionRepository.save(current);
        return tenantSubscriptionMapper.toResponseDto(saved);
        // TODO: PlatformAuditLog.log(admin, tenant, "PLAN_OVERRIDE")
    }

    @Transactional
    public TenantSubscriptionResponseDto extendSubscription(UUID tenantId, ExtendSubscriptionRequestDto dto) {
        TenantSubscription current = tenantSubscriptionRepository
                .findByTenantIdAndStatus(tenantId, SubscriptionStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("No active subscription for this tenant"));

        current.setExpiresAt(dto.getNewExpiresAt());
        TenantSubscription saved = tenantSubscriptionRepository.save(current);
        return tenantSubscriptionMapper.toResponseDto(saved);
    }
}