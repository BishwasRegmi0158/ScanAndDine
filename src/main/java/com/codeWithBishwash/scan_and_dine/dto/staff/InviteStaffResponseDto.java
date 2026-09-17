package com.codeWithBishwash.scan_and_dine.dto.staff;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffStatus;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class InviteStaffResponseDto {
    private UUID staffId;
    private String email;
    private StaffRole role;
    private StaffStatus status;
}