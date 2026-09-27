package com.codeWithBishwash.scan_and_dine.dto.restaurant;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RegisterRestaurantResponseDto {
    private UUID restaurantId;
    private UUID staffId;
    private String email;
    private String role;
}
