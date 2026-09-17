package com.codeWithBishwash.scan_and_dine.mapper.tenant;

import com.codeWithBishwash.scan_and_dine.dto.tenant.CreateTenantRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.tenant.TenantResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.tenant.Tenant;
import com.codeWithBishwash.scan_and_dine.enums.tenant.TenantStatus;
import org.springframework.stereotype.Component;

@Component
public class TenantMapper {

    public Tenant toEntity(CreateTenantRequestDto dto) {
        return Tenant.builder()
                .restaurantName(dto.getRestaurantName())
                .ownerEmail(dto.getOwnerEmail())
                .status(TenantStatus.TRIAL)
                .build();
    }

    public TenantResponseDto toResponseDto(Tenant tenant) {
        return TenantResponseDto.builder()
                .id(tenant.getId())
                .restaurantName(tenant.getRestaurantName())
                .ownerEmail(tenant.getOwnerEmail())
                .status(tenant.getStatus())
                .restaurantId(tenant.getRestaurant() != null ? tenant.getRestaurant().getId() : null)
                .createdAt(tenant.getCreatedAt())
                .build();
    }
}