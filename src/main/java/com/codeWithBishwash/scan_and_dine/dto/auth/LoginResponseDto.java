package com.codeWithBishwash.scan_and_dine.dto.auth;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class LoginResponseDto {
    private String token;
    private String refreshToken;
    private UUID staffId;
    private UUID restaurantId;
    private String email;
    private StaffRole role;
}