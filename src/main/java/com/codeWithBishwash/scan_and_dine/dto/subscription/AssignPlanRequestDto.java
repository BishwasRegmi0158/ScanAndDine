package com.codeWithBishwash.scan_and_dine.dto.subscription;

import com.codeWithBishwash.scan_and_dine.enums.tenant.BillingCycle;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;

import java.util.UUID;

@Getter
public class AssignPlanRequestDto {
    @NotNull
    private UUID planId;

    @NotNull
    private BillingCycle billingCycle;
}