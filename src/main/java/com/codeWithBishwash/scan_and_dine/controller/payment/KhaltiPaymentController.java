package com.codeWithBishwash.scan_and_dine.controller.payment;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.payment.KhaltiInitiateResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.payment.KhaltiPaymentStatusResponseDto;
import com.codeWithBishwash.scan_and_dine.service.payment.KhaltiPaymentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
@Tag(name = "07 Billing and Payments")
@RestController
@RequestMapping("/api/bills/{billId}/khalti")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('OWNER','MANAGER','WAITER','FINANCE')")
public class KhaltiPaymentController {

    private final KhaltiPaymentService khaltiPaymentService;

    // Staff taps "Pay with Khalti": the response's paymentUrl is shown as a QR code.
    @PostMapping
    public ResponseEntity<ApiResponseDto<KhaltiInitiateResponseDto>> initiate(
            @PathVariable UUID billId,
            @AuthenticationPrincipal CustomUserDetails user) {

        KhaltiInitiateResponseDto response =
                khaltiPaymentService.initiateForStaff(billId, user.getRestaurantId(), user.getStaffId());
        return ResponseEntity.ok(ApiResponseDto.success("Khalti payment ready", response));
    }

    // The staff screen polls this while the QR is showing.
    @GetMapping("/status")
    public ResponseEntity<ApiResponseDto<KhaltiPaymentStatusResponseDto>> status(
            @PathVariable UUID billId,
            @AuthenticationPrincipal CustomUserDetails user) {

        return ResponseEntity.ok(ApiResponseDto.success("Payment status",
                khaltiPaymentService.getStatusForStaff(billId, user.getRestaurantId())));
    }

    @PostMapping("/cancel")
    public ResponseEntity<ApiResponseDto<KhaltiPaymentStatusResponseDto>> cancel(
            @PathVariable UUID billId,
            @AuthenticationPrincipal CustomUserDetails user) {

        return ResponseEntity.ok(ApiResponseDto.success("Payment attempt cancelled",
                khaltiPaymentService.cancelActiveAttempt(billId, user.getRestaurantId())));
    }
}