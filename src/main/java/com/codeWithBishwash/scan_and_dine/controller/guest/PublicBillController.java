package com.codeWithBishwash.scan_and_dine.controller.guest;

import com.codeWithBishwash.scan_and_dine.config.ratelimit.RateLimit;
import com.codeWithBishwash.scan_and_dine.dto.bill.GuestBillResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.payment.KhaltiInitiateResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.payment.KhaltiPaymentStatusResponseDto;
import com.codeWithBishwash.scan_and_dine.enums.auth.RateLimitKeyType;
import com.codeWithBishwash.scan_and_dine.service.bill.GuestBillService;
import com.codeWithBishwash.scan_and_dine.service.payment.KhaltiPaymentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
@Tag(name = "07 Billing and Payments")
// The guest proves "this phone made this order" with the X-Guest-Token header (never in the URL: URLs get logged).
@RestController
@RequestMapping("/api/public/restaurants/{restaurantId}/bill")
@RequiredArgsConstructor
public class PublicBillController {

    private static final String TOKEN_HEADER = "X-Guest-Token";

    private final GuestBillService guestBillService;
    private final KhaltiPaymentService khaltiPaymentService;

    @RateLimit(endpoint = "guest-bill", keyType = RateLimitKeyType.IP)
    @GetMapping
    public ResponseEntity<ApiResponseDto<GuestBillResponseDto>> viewBill(
            @PathVariable UUID restaurantId,
            @RequestHeader(TOKEN_HEADER) String guestToken) {

        return ResponseEntity.ok(ApiResponseDto.success("Bill",
                guestBillService.getBill(restaurantId, guestToken)));
    }

    @RateLimit(endpoint = "guest-khalti-initiate", keyType = RateLimitKeyType.IP)
    @PostMapping("/khalti")
    public ResponseEntity<ApiResponseDto<KhaltiInitiateResponseDto>> payWithKhalti(
            @PathVariable UUID restaurantId,
            @RequestHeader(TOKEN_HEADER) String guestToken) {

        return ResponseEntity.ok(ApiResponseDto.success("Khalti payment ready",
                khaltiPaymentService.initiateForGuest(restaurantId, guestToken)));
    }

    @RateLimit(endpoint = "guest-khalti-status", keyType = RateLimitKeyType.IP)
    @GetMapping("/khalti/status")
    public ResponseEntity<ApiResponseDto<KhaltiPaymentStatusResponseDto>> paymentStatus(
            @PathVariable UUID restaurantId,
            @RequestHeader(TOKEN_HEADER) String guestToken) {

        return ResponseEntity.ok(ApiResponseDto.success("Payment status",
                khaltiPaymentService.getStatusForGuest(restaurantId, guestToken)));
    }
}