package com.codeWithBishwash.scan_and_dine.dto.staff;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class StaffListItemDto {
    private UUID id;
    private String name;
    private String email;
    private StaffRole role;
    private StaffStatus status;
    private Instant createdAt;
}