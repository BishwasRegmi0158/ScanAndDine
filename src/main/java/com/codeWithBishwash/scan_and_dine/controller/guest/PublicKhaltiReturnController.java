package com.codeWithBishwash.scan_and_dine.controller.guest;

import com.codeWithBishwash.scan_and_dine.config.ratelimit.RateLimit;
import com.codeWithBishwash.scan_and_dine.dto.payment.KhaltiPaymentStatusResponseDto;
import com.codeWithBishwash.scan_and_dine.enums.auth.RateLimitKeyType;
import com.codeWithBishwash.scan_and_dine.exception.PaymentGatewayException;
import com.codeWithBishwash.scan_and_dine.service.payment.KhaltiPaymentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
@Tag(name = "07 Billing and Payments")
@RestController
@RequestMapping("/api/public/khalti")
@RequiredArgsConstructor
public class PublicKhaltiReturnController {

    private final KhaltiPaymentService khaltiPaymentService;

    // Only `pidx` is read from the URL. Everything else Khalti appends is ignored: the truth comes from a lookup.
    @RateLimit(endpoint = "khalti-return", keyType = RateLimitKeyType.IP)
    @GetMapping("/return")
    public ResponseEntity<String> handleReturn(@RequestParam String pidx) {
        try {
            KhaltiPaymentStatusResponseDto result = khaltiPaymentService.verifyFromReturn(pidx);
            String heading = switch (result.getAttemptStatus()) {
                case COMPLETED -> "Payment successful";
                case REVIEW_REQUIRED -> "Payment received";
                case INITIATED -> "Payment processing";
                case CANCELLED -> "Payment cancelled";
                case EXPIRED -> "Link expired";
            };
            return page(heading, result.getMessage());
        } catch (PaymentGatewayException e) {
            return page("Please wait",
                    "We couldn't confirm your payment just yet. If money was deducted, please show this screen to a staff member.");
        }
    }

    // Plain page so it works before any frontend exists. Later, swap for a redirect to your app.
    // All text here is our own constant wording; nothing from the request is echoed back.
    private ResponseEntity<String> page(String heading, String message) {
        String html = """
                <!DOCTYPE html>
                <html><head><meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>%s</title>
                <style>
                body{font-family:sans-serif;display:flex;align-items:center;justify-content:center;min-height:100vh;margin:0;background:#f6f6f6}
                .card{background:#fff;padding:32px;border-radius:12px;max-width:340px;text-align:center;box-shadow:0 2px 12px rgba(0,0,0,.08)}
                </style></head>
                <body><div class="card"><h2>%s</h2><p>%s</p></div></body></html>
                """.formatted(heading, heading, message);
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(html);
    }
}