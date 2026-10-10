package com.codeWithBishwash.scan_and_dine.controller.auth;

import com.codeWithBishwash.scan_and_dine.config.ratelimit.RateLimit;
import com.codeWithBishwash.scan_and_dine.dto.auth.*;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.password.ForgotPasswordRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.password.ResetPasswordRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.password.ResetTokenInfoResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.restaurant.RegisterRestaurantRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.restaurant.RegisterRestaurantResponseDto;
import com.codeWithBishwash.scan_and_dine.enums.auth.RateLimitKeyType;
import com.codeWithBishwash.scan_and_dine.service.auth.AuthService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@Tag(name = "01 Authentication")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register-restaurant")
    public ResponseEntity<ApiResponseDto<RegisterRestaurantResponseDto>> register(
            @Valid @RequestBody RegisterRestaurantRequestDto request) {

        RegisterRestaurantResponseDto response = authService.registerRestaurant(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Restaurant registered successfully", response));
    }

    @RateLimit(endpoint = "login", keyType = RateLimitKeyType.IP)
    @PostMapping("/login")
    public ResponseEntity<ApiResponseDto<LoginResponseDto>> login(@RequestBody LoginRequestDto request) {
        LoginResponseDto response = authService.login(request);
        return ResponseEntity.ok(ApiResponseDto.success("Login successful", response));
    }

    @RateLimit(endpoint = "forgot-password", keyType = RateLimitKeyType.IP)
    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponseDto<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequestDto request) {
        authService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponseDto.success(
                "If an account with that email exists, a reset link has been sent", null));
    }

    @RateLimit(endpoint = "reset-password-validate", keyType = RateLimitKeyType.IP)
    @GetMapping("/reset-password/{token}")
    public ResponseEntity<ApiResponseDto<ResetTokenInfoResponseDto>> validateResetToken(
            @PathVariable String token) {

        ResetTokenInfoResponseDto response = authService.validateResetToken(token);
        return ResponseEntity.ok(ApiResponseDto.success("Token is valid", response));
    }


    @RateLimit(endpoint = "reset-password", keyType = RateLimitKeyType.IP)
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponseDto<Void>> resetPassword(
            @Valid @RequestBody ResetPasswordRequestDto dto) {

        authService.resetPassword(dto);
        return ResponseEntity.ok(ApiResponseDto.success("Password reset successfully", null));
    }

    @RateLimit(endpoint = "invite-validate", keyType = RateLimitKeyType.IP)
    @GetMapping("/invite/{token}")
    public ResponseEntity<ApiResponseDto<InviteInfoResponseDto>> validateInvite(@PathVariable String token) {
        InviteInfoResponseDto response = authService.validateInviteToken(token);
        return ResponseEntity.ok(ApiResponseDto.success("Token is valid", response));
    }

    @RateLimit(endpoint = "accept-invite", keyType = RateLimitKeyType.IP)
    @PostMapping("/accept-invite")
    public ResponseEntity<ApiResponseDto<Void>> acceptInvite(@Valid @RequestBody AcceptInviteRequestDto dto) {
        authService.acceptInvite(dto);
        return ResponseEntity.ok(ApiResponseDto.success("Account activated successfully", null));
    }
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponseDto<RefreshTokenResponseDto>> refresh(
            @Valid @RequestBody RefreshTokenRequestDto dto) {
        RefreshTokenResponseDto response = authService.refreshAccessToken(dto);
        return ResponseEntity.ok(ApiResponseDto.success("Token refreshed successfully", response));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponseDto<Void>> logout(
            @Valid @RequestBody RefreshTokenRequestDto dto) {
        authService.logout(dto);
        return ResponseEntity.ok(ApiResponseDto.success("Logged out successfully", null));
    }
}