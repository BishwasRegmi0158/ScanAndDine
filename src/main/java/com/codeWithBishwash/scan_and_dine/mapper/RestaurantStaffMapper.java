package com.codeWithBishwash.scan_and_dine.mapper;

import com.codeWithBishwash.scan_and_dine.dto.restaurent.RegisterRestaurantRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.restaurent.RegisterRestaurantResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.staff.InviteStaffResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.enums.StaffRole;
import org.springframework.stereotype.Component;

@Component
public class RestaurantStaffMapper {

    // DTO -> Entity (used during registration, before saving)
    public RestaurantStaff toOwnerEntity(RegisterRestaurantRequestDto dto, Restaurant restaurant, String encodedPassword) {
        return RestaurantStaff.builder()
                .restaurant(restaurant)
                .name(dto.getOwnerName())
                .email(dto.getEmail())
                .password(encodedPassword)
                .role(StaffRole.OWNER)
                .build();
    }

    // Entity -> DTO (used in the registration response)
    public RegisterRestaurantResponseDto toResponseDto(RestaurantStaff staff) {
        return new RegisterRestaurantResponseDto(
                staff.getRestaurant().getId(),
                staff.getId(),
                staff.getEmail(),
                staff.getRole().name()
        );
    }

    // Entity -> DTO (used in the invite-staff response)
    public InviteStaffResponseDto toInviteStaffResponseDto(RestaurantStaff staff) {
        return InviteStaffResponseDto.builder()
                .staffId(staff.getId())
                .email(staff.getEmail())
                .role(staff.getRole())
                .status(staff.getStatus())
                .build();
    }
}