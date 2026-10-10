package com.codeWithBishwash.scan_and_dine.controller.guest;

import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.reservation.CreateReservationRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.reservation.ReservationResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.reservation.TableAvailabilityDto;
import com.codeWithBishwash.scan_and_dine.enums.reservation.ReservationSource;
import com.codeWithBishwash.scan_and_dine.service.reservation.ReservationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
@Tag(name = "06 Reservation")
@RestController
@RequestMapping("/api/public/restaurants/{restaurantId}/reservations")
@RequiredArgsConstructor
public class PublicReservationController {

    private final ReservationService reservationService;

    @GetMapping("/availability")
    public ResponseEntity<ApiResponseDto<List<TableAvailabilityDto>>> getAvailability(
            @PathVariable UUID restaurantId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {

        List<TableAvailabilityDto> response = reservationService.getTableAvailability(restaurantId, startTime, endTime);
        return ResponseEntity.ok(ApiResponseDto.success("Table availability fetched successfully", response));
    }

    @PostMapping
    public ResponseEntity<ApiResponseDto<ReservationResponseDto>> createReservation(
            @PathVariable UUID restaurantId,
            @Valid @RequestBody CreateReservationRequestDto dto) {

        ReservationResponseDto response =
                reservationService.createReservation(restaurantId, dto, ReservationSource.ONLINE, null);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Reservation request submitted successfully. Awaiting staff approval.", response));
    }
}