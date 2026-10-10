package com.codeWithBishwash.scan_and_dine.controller.restaurant;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.staff.InviteStaffRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.staff.InviteStaffResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.staff.StaffListItemDto;
import com.codeWithBishwash.scan_and_dine.service.restaurant.StaffService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
@Tag(name = "02 Restaurant Setup")
@RestController
@RequestMapping("/api/staff")
@RequiredArgsConstructor
@EnableMethodSecurity
public class StaffController {

    private final StaffService staffService;

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    public ResponseEntity<ApiResponseDto<InviteStaffResponseDto>> inviteStaff(
            @Valid @RequestBody InviteStaffRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        InviteStaffResponseDto response = staffService.inviteStaff(dto,
                currentUser.getStaff().getRole(),
                currentUser.getRestaurantId());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Staff invited successfully", response));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    public ResponseEntity<ApiResponseDto<List<StaffListItemDto>>> listStaff(
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        List<StaffListItemDto> response = staffService.listStaff(currentUser.getRestaurantId());

        return ResponseEntity.ok(ApiResponseDto.success("Staff retrieved successfully", response));
    }

    @PatchMapping("/{staffId}/deactivate")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    public ResponseEntity<ApiResponseDto<Void>> deactivateStaff(
            @PathVariable UUID staffId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        staffService.deactivateStaff(
                staffId,
                currentUser.getStaffId(),
                currentUser.getStaff().getRole(),
                currentUser.getRestaurantId());

        return ResponseEntity.ok(ApiResponseDto.success("Staff deactivated successfully", null));
    }

    @PatchMapping("/{staffId}/reactivate")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    public ResponseEntity<ApiResponseDto<Void>> reactivateStaff(
            @PathVariable UUID staffId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        staffService.reactivateStaff(
                staffId,
                currentUser.getStaff().getRole(),
                currentUser.getRestaurantId());

        return ResponseEntity.ok(ApiResponseDto.success("Staff reactivated successfully", null));
    }

    @PostMapping("/{staffId}/resend-invite")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    public ResponseEntity<ApiResponseDto<InviteStaffResponseDto>> resendInvite(
            @PathVariable UUID staffId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        InviteStaffResponseDto response = staffService.resendInvite(staffId, currentUser.getRestaurantId());

        return ResponseEntity.ok(ApiResponseDto.success("Invite resent successfully", response));
    }
}