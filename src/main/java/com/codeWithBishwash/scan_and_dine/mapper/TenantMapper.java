package com.codeWithBishwash.scan_and_dine.mapper;

import com.codeWithBishwash.scan_and_dine.dto.tenant.CreateTenantRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.tenant.TenantResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.Tenant;
import com.codeWithBishwash.scan_and_dine.enums.TenantStatus;
import org.springframework.stereotype.Component;

@Component
public class TenantMapper {

    public Tenant toEntity(CreateTenantRequestDto dto) {
        return Tenant.builder()
                .restaurantName(dto.getRestaurantName())
                .subdomain(dto.getSubdomain())
                .ownerEmail(dto.getOwnerEmail())
                .status(TenantStatus.TRIAL)
                .build();
    }

    public TenantResponseDto toResponseDto(Tenant tenant) {
        return TenantResponseDto.builder()
                .id(tenant.getId())
                .restaurantName(tenant.getRestaurantName())
                .subdomain(tenant.getSubdomain())
                .ownerEmail(tenant.getOwnerEmail())
                .status(tenant.getStatus())
                .restaurantId(tenant.getRestaurant() != null ? tenant.getRestaurant().getId() : null)
                .createdAt(tenant.getCreatedAt())
                .build();
    }
}