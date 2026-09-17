package com.codeWithBishwash.scan_and_dine.mapper.tenant;

import com.codeWithBishwash.scan_and_dine.dto.subscription.TenantSubscriptionResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.tenant.TenantSubscription;
import org.springframework.stereotype.Component;

@Component
public class TenantSubscriptionMapper {

    public TenantSubscriptionResponseDto toResponseDto(TenantSubscription subscription) {
        return TenantSubscriptionResponseDto.builder()
                .id(subscription.getId())
                .tenantId(subscription.getTenant().getId())
                .planName(subscription.getPlan().getPlanName())
                .billingCycle(subscription.getBillingCycle().name())
                .expiresAt(subscription.getExpiresAt())
                .status(subscription.getStatus())
                .build();
    }
}