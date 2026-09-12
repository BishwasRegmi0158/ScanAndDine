package com.codeWithBishwash.scan_and_dine.dto.subscription;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class ExtendSubscriptionRequestDto {
    @NotNull
    @Future
    private LocalDateTime newExpiresAt;
}