package com.codeWithBishwash.scan_and_dine.dto.payment;

import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentStatus;
import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentTransactionStatus;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KhaltiPaymentStatusResponseDto {

    private UUID billId;
    private String billNumber;
    private String pidx;
    private PaymentTransactionStatus attemptStatus;
    private String gatewayStatus;          // Khalti's own wording
    private PaymentStatus billPaymentStatus;
    private Long amount;
    private String message; // safe to show to a guest
    private String reviewNote;
}