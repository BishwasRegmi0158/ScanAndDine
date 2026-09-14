package com.codeWithBishwash.scan_and_dine.dto.menu;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class LowStockAlertResponseDto {
    private UUID itemId;
    private String itemName;
    private UUID categoryId;
    private UUID flaggedByStaffId;
    private Instant flaggedAt;
}