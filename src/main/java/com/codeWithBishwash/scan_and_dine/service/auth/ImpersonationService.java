package com.codeWithBishwash.scan_and_dine.service.auth;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.admin.ImpersonationRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.admin.ImpersonationResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.entity.auth.SuperAdmin;
import com.codeWithBishwash.scan_and_dine.entity.tenant.Tenant;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffStatus;
import com.codeWithBishwash.scan_and_dine.exception.InvalidStaffOperationException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantStaffRepository;
import com.codeWithBishwash.scan_and_dine.repository.tenant.TenantRepository;
import com.codeWithBishwash.scan_and_dine.service.audit.AuditLogService;
import com.codeWithBishwash.scan_and_dine.utils.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ImpersonationService {

    private final TenantRepository tenantRepository;
    private final RestaurantStaffRepository restaurantStaffRepository;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;

    @Value("${app.impersonation.expiration-minutes}")
    private int impersonationExpirationMinutes;

    @Transactional
    public ImpersonationResponseDto startImpersonation(UUID tenantId, ImpersonationRequestDto dto, SuperAdmin admin) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found"));

        if (tenant.getRestaurant() == null) {
            throw new InvalidStaffOperationException("This tenant has not completed onboarding — no restaurant linked yet");
        }

        UUID restaurantId = tenant.getRestaurant().getId();

        RestaurantStaff targetStaff;

        if (dto.getStaffId() != null) {
            targetStaff = restaurantStaffRepository
                    .findByIdAndRestaurantIdAndStatus(dto.getStaffId(), restaurantId, StaffStatus.ACTIVE)
                    .orElseThrow(() -> new ResourceNotFoundException("Active staff member not found"));
        } else {
            StaffRole role = dto.getRole() != null ? dto.getRole() : StaffRole.OWNER;
            targetStaff = restaurantStaffRepository
                    .findFirstByRestaurantIdAndRoleAndStatus(restaurantId, role, StaffStatus.ACTIVE)
                    .orElseThrow(() -> new ResourceNotFoundException("No active staff with role " + role + " found for this restaurant"));
        }

        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + targetStaff.getRole().name()));
        CustomUserDetails userDetails = new CustomUserDetails(targetStaff, authorities);

        String token = jwtService.generateImpersonationToken(userDetails, admin.getId());

        auditLogService.log(admin, tenant,
                "IMPERSONATE_SESSION[" + targetStaff.getRole().name() + ":" + targetStaff.getEmail() + "]");

        return ImpersonationResponseDto.builder()
                .token(token)
                .restaurantId(restaurantId)
                .impersonatingAsEmail(targetStaff.getEmail())
                .impersonatingAsRole(targetStaff.getRole())
                .expiresInMinutes(impersonationExpirationMinutes)
                .build();
    }
}