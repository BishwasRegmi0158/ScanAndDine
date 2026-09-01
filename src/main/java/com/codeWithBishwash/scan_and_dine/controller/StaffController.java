package com.codeWithBishwash.scan_and_dine.controller;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.staff.InviteStaffRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.staff.InviteStaffResponseDto;
import com.codeWithBishwash.scan_and_dine.service.StaffService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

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

        InviteStaffResponseDto response = staffService.inviteStaff(dto, currentUser.getRestaurantId());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Staff invited successfully", response));
    }
}