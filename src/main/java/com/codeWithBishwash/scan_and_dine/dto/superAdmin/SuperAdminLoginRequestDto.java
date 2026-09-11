package com.codeWithBishwash.scan_and_dine.dto.superAdmin;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class SuperAdminLoginRequestDto {
    private String email;
    private String password;
}