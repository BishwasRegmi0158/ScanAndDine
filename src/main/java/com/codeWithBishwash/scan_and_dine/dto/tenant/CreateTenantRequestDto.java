package com.codeWithBishwash.scan_and_dine.dto.tenant;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;

@Getter
public class CreateTenantRequestDto {
    @NotBlank
    private String restaurantName;

    @NotBlank
    private String subdomain;

    @NotBlank
    @Email
    private String ownerEmail;
}