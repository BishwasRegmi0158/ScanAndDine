package com.codeWithBishwash.scan_and_dine.dto.admin;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;
import lombok.Getter;

import java.util.UUID;

@Getter
public class ImpersonationRequestDto {
    private UUID staffId;   // optional — impersonate this exact person
    private StaffRole role; // optional — impersonate any active staff with this role (ignored if staffId is set)
}