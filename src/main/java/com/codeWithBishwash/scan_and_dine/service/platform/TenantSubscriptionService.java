package com.codeWithBishwash.scan_and_dine.service.platform;

import com.codeWithBishwash.scan_and_dine.dto.subscription.AssignPlanRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.subscription.ExtendSubscriptionRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.subscription.TenantSubscriptionResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.tenant.SubscriptionPlan;
import com.codeWithBishwash.scan_and_dine.entity.auth.SuperAdmin;
import com.codeWithBishwash.scan_and_dine.entity.tenant.Tenant;
import com.codeWithBishwash.scan_and_dine.entity.tenant.TenantSubscription;
import com.codeWithBishwash.scan_and_dine.enums.tenant.BillingCycle;
import com.codeWithBishwash.scan_and_dine.enums.tenant.SubscriptionStatus;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.tenant.TenantSubscriptionMapper;
import com.codeWithBishwash.scan_and_dine.repository.tenant.SubscriptionPlanRepository;
import com.codeWithBishwash.scan_and_dine.repository.tenant.TenantSubscriptionRepository;
import com.codeWithBishwash.scan_and_dine.service.audit.AuditLogService;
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
    private final AuditLogService auditLogService;

    @Value("${app.trial.duration-days}")
    private int trialDurationDays;

    @Value("${app.trial.plan-name}")
    private String trialPlanName;

    @Transactional
    public TenantSubscription createTrialSubscription(Tenant tenant) {
        SubscriptionPlan trialPlan = subscriptionPlanRepository.findByPlanName(trialPlanName)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Trial plan '" + trialPlanName + "' not seeded — create it before registering tenants"));

        TenantSubscription subscription = TenantSubscription.builder()
                .tenant(tenant)
                .plan(trialPlan)
                .billingCycle(BillingCycle.MONTHLY)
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

    @Transactional
    public TenantSubscriptionResponseDto assignPlan(UUID tenantId, AssignPlanRequestDto dto, SuperAdmin admin) {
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
        auditLogService.log(admin, current.getTenant(), "PLAN_OVERRIDE");
        return tenantSubscriptionMapper.toResponseDto(saved);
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