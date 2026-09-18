package com.codeWithBishwash.scan_and_dine.mapper.restaurant;

import com.codeWithBishwash.scan_and_dine.dto.auth.LoginResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.restaurent.RegisterRestaurantRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.restaurent.RegisterRestaurantResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.staff.InviteStaffRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.staff.InviteStaffResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.staff.StaffListItemDto;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffStatus;
import org.springframework.stereotype.Component;

@Component
public class RestaurantStaffMapper {

    public RestaurantStaff toOwnerEntity(RegisterRestaurantRequestDto dto, Restaurant restaurant, String encodedPassword) {
        return RestaurantStaff.builder()
                .restaurant(restaurant)
                .name(dto.getOwnerName())
                .email(dto.getEmail())
                .password(encodedPassword)
                .role(StaffRole.OWNER)
                .status(StaffStatus.ACTIVE)
                .build();
    }

    public RegisterRestaurantResponseDto toResponseDto(RestaurantStaff staff) {
        return RegisterRestaurantResponseDto.builder()
                .restaurantId(staff.getRestaurant().getId())
                .staffId(staff.getId())
                .email(staff.getEmail())
                .role(staff.getRole().name())
                .build();
    }

    public InviteStaffResponseDto toInviteStaffResponseDto(RestaurantStaff staff) {
        return InviteStaffResponseDto.builder()
                .staffId(staff.getId())
                .email(staff.getEmail())
                .role(staff.getRole())
                .status(staff.getStatus())
                .build();
    }

    public LoginResponseDto toLoginResponseDto(RestaurantStaff staff, String token, String refreshToken) {
        return LoginResponseDto.builder()
                .token(token)
                .refreshToken(refreshToken)
                .staffId(staff.getId())
                .restaurantId(staff.getRestaurant().getId())
                .email(staff.getEmail())
                .role(staff.getRole())
                .build();
    }

    public RestaurantStaff toInviteEntity(InviteStaffRequestDto dto, Restaurant restaurant) {
        return RestaurantStaff.builder()
                .email(dto.getEmail())
                .role(dto.getRole())
                .restaurant(restaurant)
                .status(StaffStatus.PENDING)
                .password(null)
                .build();
    }

    public StaffListItemDto toStaffListItemDto(RestaurantStaff staff) {
        return StaffListItemDto.builder()
                .id(staff.getId())
                .name(staff.getName())
                .email(staff.getEmail())
                .role(staff.getRole())
                .status(staff.getStatus())
                .createdAt(staff.getCreatedAt())
                .build();
    }
}