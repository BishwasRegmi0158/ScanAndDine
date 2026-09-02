package com.codeWithBishwash.scan_and_dine.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AcceptInviteRequestDto {

    @NotBlank
    private String token;

    @NotBlank
    private String name;

    @NotBlank
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String newPassword;
}