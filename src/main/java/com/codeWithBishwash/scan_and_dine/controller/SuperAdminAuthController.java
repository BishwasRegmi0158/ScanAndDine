package com.codeWithBishwash.scan_and_dine.controller;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.superAdmin.SuperAdminLoginRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.superAdmin.SuperAdminLoginResponseDto;
import com.codeWithBishwash.scan_and_dine.service.SuperAdminAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/auth")
@RequiredArgsConstructor
public class SuperAdminAuthController {

    private final SuperAdminAuthService superAdminAuthService;

    @PostMapping("/login")
    public ResponseEntity<ApiResponseDto<SuperAdminLoginResponseDto>> login(
            @Valid @RequestBody SuperAdminLoginRequestDto request) {
        SuperAdminLoginResponseDto response = superAdminAuthService.login(request);
        return ResponseEntity.ok(ApiResponseDto.success("Login successful", response));
    }
}