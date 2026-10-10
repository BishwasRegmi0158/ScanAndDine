package com.codeWithBishwash.scan_and_dine.controller.kds;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.kds.KdsTicketResponseDto;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.PrepStation;
import com.codeWithBishwash.scan_and_dine.service.kds.KdsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
@Tag(name = "04 Orders and Kitchen")
@RestController
@RequestMapping("/api/kds")
@RequiredArgsConstructor
public class KdsController {

    private final KdsService kdsService;

    // KDS-01: kitchen/bar screen loads its current queue for one station on page load/reconnect.
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','WAITER','KITCHEN','VIEWER')")
    @GetMapping("/station/{station}")
    public ResponseEntity<ApiResponseDto<List<KdsTicketResponseDto>>> getStationQueue(
            @PathVariable PrepStation station,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        List<KdsTicketResponseDto> queue =
                kdsService.getStationQueue(currentUser.getRestaurantId(), station);
        return ResponseEntity.ok(ApiResponseDto.success("Station queue fetched successfully", queue));
    }
}