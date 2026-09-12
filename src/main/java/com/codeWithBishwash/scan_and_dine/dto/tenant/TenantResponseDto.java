package com.codeWithBishwash.scan_and_dine.dto.tenant;

import com.codeWithBishwash.scan_and_dine.enums.TenantStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class TenantResponseDto {
    private UUID id;
    private String restaurantName;
    private String subdomain;
    private String ownerEmail;
    private TenantStatus status;
    private UUID restaurantId; // null until onboarding links a Restaurant
    private LocalDateTime createdAt;
}