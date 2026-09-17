package com.codeWithBishwash.scan_and_dine.dto.subscription;

import com.codeWithBishwash.scan_and_dine.enums.tenant.SubscriptionStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class TenantSubscriptionResponseDto {
    private UUID id;
    private UUID tenantId;
    private String planName;
    private String billingCycle;
    private LocalDateTime expiresAt;
    private SubscriptionStatus status;
}