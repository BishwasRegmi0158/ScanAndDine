package com.codeWithBishwash.scan_and_dine.dto.restaurent;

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
    UUID restaurantId;
    UUID staffId;
    String email;
    String role;

}
