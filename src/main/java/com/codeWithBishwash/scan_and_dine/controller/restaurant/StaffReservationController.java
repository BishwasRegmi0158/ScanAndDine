package com.codeWithBishwash.scan_and_dine.controller.restaurant;

import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.reservation.ReservationResponseDto;
import com.codeWithBishwash.scan_and_dine.service.reservation.ReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/staff/restaurants/{restaurantId}/reservations")
@RequiredArgsConstructor
public class StaffReservationController {

    private final ReservationService reservationService;

    @PatchMapping("/{reservationId}/approve")
    public ResponseEntity<ApiResponseDto<ReservationResponseDto>> approve(@PathVariable UUID reservationId) {
        ReservationResponseDto response = reservationService.approveReservation(reservationId);
        return ResponseEntity.ok(ApiResponseDto.success("Reservation approved", response));
    }

    @PatchMapping("/{reservationId}/reject")
    public ResponseEntity<ApiResponseDto<ReservationResponseDto>> reject(@PathVariable UUID reservationId) {
        ReservationResponseDto response = reservationService.rejectReservation(reservationId);
        return ResponseEntity.ok(ApiResponseDto.success("Reservation rejected", response));
    }

    @PatchMapping("/{reservationId}/seat")
    public ResponseEntity<ApiResponseDto<ReservationResponseDto>> seatGuest(@PathVariable UUID reservationId) {
        ReservationResponseDto response = reservationService.seatGuest(reservationId);
        return ResponseEntity.ok(ApiResponseDto.success("Guest seated successfully", response));
    }

    @PatchMapping("/{reservationId}/extend")
    public ResponseEntity<ApiResponseDto<ReservationResponseDto>> extendStay(
            @PathVariable UUID reservationId,
            @RequestParam int minutes) {
        ReservationResponseDto response = reservationService.extendStay(reservationId, minutes);
        return ResponseEntity.ok(ApiResponseDto.success("Reservation stay extended", response));
    }
}