package com.codeWithBishwash.scan_and_dine.dto.superAdmin;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class SuperAdminLoginResponseDto {
    private String token;
    private String fullName;
    private String role;
}