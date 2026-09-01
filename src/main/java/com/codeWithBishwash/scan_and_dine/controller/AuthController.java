package com.codeWithBishwash.scan_and_dine.controller;

import com.codeWithBishwash.scan_and_dine.dto.auth.AcceptInviteRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.auth.InviteInfoResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.auth.LoginRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.auth.LoginResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.restaurent.RegisterRestaurantRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.restaurent.RegisterRestaurantResponseDto;
import com.codeWithBishwash.scan_and_dine.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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

    @PostMapping("/login")
    public ResponseEntity<ApiResponseDto<LoginResponseDto>> login(
            @Valid @RequestBody LoginRequestDto request) {

        LoginResponseDto response = authService.login(request);

        return ResponseEntity.ok(ApiResponseDto.success("Login successful", response));
    }

    @GetMapping("/invite/{token}")
    public ResponseEntity<ApiResponseDto<InviteInfoResponseDto>> validateInvite(@PathVariable String token) {
        InviteInfoResponseDto response = authService.validateInviteToken(token);
        return ResponseEntity.ok(ApiResponseDto.success("Token is valid", response));
    }

    @PostMapping("/accept-invite")
    public ResponseEntity<ApiResponseDto<Void>> acceptInvite(@Valid @RequestBody AcceptInviteRequestDto dto) {
        authService.acceptInvite(dto);
        return ResponseEntity.ok(ApiResponseDto.success("Account activated successfully", null));
    }
}