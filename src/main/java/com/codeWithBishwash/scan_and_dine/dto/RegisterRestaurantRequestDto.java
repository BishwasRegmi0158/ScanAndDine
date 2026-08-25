package com.codeWithBishwash.scan_and_dine.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor


public class RegisterRestaurantRequestDto {
    @NotBlank String restaurantName;
    String address;
    @NotBlank String ownerName;
    @Email
    @NotBlank String email;
    @NotBlank @Size(min = 6, max = 20)
    String password;
}
