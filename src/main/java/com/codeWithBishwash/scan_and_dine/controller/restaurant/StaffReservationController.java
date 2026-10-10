package com.codeWithBishwash.scan_and_dine.controller.restaurant;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.reservation.CreateReservationRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.reservation.ReservationResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.table.TableLiveStatusDto;
import com.codeWithBishwash.scan_and_dine.enums.reservation.ReservationSource;
import com.codeWithBishwash.scan_and_dine.service.reservation.ReservationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
@Tag(name = "06 Reservation")
@RestController
@RequestMapping("/api/staff/restaurants/{restaurantId}/reservations")
@RequiredArgsConstructor
public class StaffReservationController {

    private final ReservationService reservationService;

    @PostMapping
    public ResponseEntity<ApiResponseDto<ReservationResponseDto>> createReservation(
            @PathVariable UUID restaurantId,
            @Valid @RequestBody CreateReservationRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        ReservationResponseDto response = reservationService.createReservation(
                restaurantId, dto, ReservationSource.STAFF, userDetails.getStaff());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Reservation created and confirmed", response));
    }


    @GetMapping("/live-status")
    public ResponseEntity<ApiResponseDto<List<TableLiveStatusDto>>> getLiveStatus(
            @PathVariable UUID restaurantId) {

        List<TableLiveStatusDto> response = reservationService.getLiveTableStatus(restaurantId);
        return ResponseEntity.ok(ApiResponseDto.success("Live table status fetched successfully", response));
    }

    @PatchMapping("/{id}/approve")
    public ResponseEntity<ApiResponseDto<ReservationResponseDto>> approve(
            @PathVariable UUID id, @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(ApiResponseDto.success("Reservation approved",
                reservationService.approveReservation(id, userDetails.getStaff())));
    }

    @PatchMapping("/{id}/reject")
    public ResponseEntity<ApiResponseDto<ReservationResponseDto>> reject(
            @PathVariable UUID id, @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(ApiResponseDto.success("Reservation rejected",
                reservationService.rejectReservation(id, userDetails.getStaff())));
    }

    @PatchMapping("/{id}/seat")
    public ResponseEntity<ApiResponseDto<ReservationResponseDto>> seat(
            @PathVariable UUID id, @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(ApiResponseDto.success("Guest seated successfully",
                reservationService.seatGuest(id, userDetails.getStaff())));
    }

    @PatchMapping("/{id}/complete")
    public ResponseEntity<ApiResponseDto<ReservationResponseDto>> complete(
            @PathVariable UUID id, @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(ApiResponseDto.success("Reservation completed",
                reservationService.completeReservation(id, userDetails.getStaff())));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ApiResponseDto<ReservationResponseDto>> cancel(
            @PathVariable UUID id, @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(ApiResponseDto.success("Reservation cancelled",
                reservationService.cancelReservation(id, userDetails.getStaff())));
    }

    @PatchMapping("/{id}/free-table")
    public ResponseEntity<ApiResponseDto<ReservationResponseDto>> freeTable(
            @PathVariable UUID id, @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(ApiResponseDto.success("Table marked available",
                reservationService.markTableAvailable(id, userDetails.getStaff())));
    }
}