package com.codeWithBishwash.scan_and_dine.dto.admin;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class ImpersonationResponseDto {
    private String token;
    private UUID restaurantId;
    private String impersonatingAsEmail;
    private StaffRole impersonatingAsRole;
    private int expiresInMinutes;
}