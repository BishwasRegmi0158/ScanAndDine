package com.codeWithBishwash.scan_and_dine.controller;

import com.codeWithBishwash.scan_and_dine.dto.restaurent.RegisterRestaurantRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.restaurent.RegisterRestaurantResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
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
}