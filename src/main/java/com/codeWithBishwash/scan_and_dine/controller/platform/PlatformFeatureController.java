package com.codeWithBishwash.scan_and_dine.controller.platform;

import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.feature.CreatePlatformFeatureRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.feature.PlatformFeatureResponseDto;
import com.codeWithBishwash.scan_and_dine.service.platform.PlatformFeatureService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/features")
@RequiredArgsConstructor
public class PlatformFeatureController {

    private final PlatformFeatureService platformFeatureService;

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDto<PlatformFeatureResponseDto>> createFeature(
            @Valid @RequestBody CreatePlatformFeatureRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Feature created successfully", platformFeatureService.createFeature(dto)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BILLING_ADMIN', 'SUPPORT_AGENT')")
    public ResponseEntity<ApiResponseDto<List<PlatformFeatureResponseDto>>> listFeatures() {
        return ResponseEntity.ok(ApiResponseDto.success("Features retrieved successfully", platformFeatureService.listFeatures()));
    }
}