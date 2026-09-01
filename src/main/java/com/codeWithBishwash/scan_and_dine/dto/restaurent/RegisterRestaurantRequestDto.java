package com.codeWithBishwash.scan_and_dine.dto.restaurent;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor


public class RegisterRestaurantRequestDto {
    @NotBlank private String restaurantName;
    private String address;
    @NotBlank private String ownerName;
    @Email
    @NotBlank private String email;
    @NotBlank @Size(min = 6, max = 20)
    private String password;
}
