package com.codeWithBishwash.scan_and_dine.mapper.restaurant;


import com.codeWithBishwash.scan_and_dine.dto.restaurant.RegisterRestaurantRequestDto;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.RestaurantStatus;
import org.springframework.stereotype.Component;

@Component
public class RestaurantMapper {

    // DTO -> Entity (used during registration, before saving)
    public Restaurant toEntity(RegisterRestaurantRequestDto dto) {
        return Restaurant.builder()
                .name(dto.getRestaurantName())
                .address(dto.getAddress())
                .status(RestaurantStatus.ACTIVE)
                .build();
    }
}