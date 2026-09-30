package com.codeWithBishwash.scan_and_dine.dto.payment;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KhaltiInitiateResponseDto {

    private UUID billId;
    private String billNumber;
    private UUID transactionId;       // our attempt id
    private String pidx;
    private String paymentUrl;        // show this as a QR code; null when the bill turned out to be paid already
    private Long amount;              // minor units
    private Instant expiresAt;
    private Boolean reusedExistingLink; // true when an active attempt already existed (double-tap safe)
    private Boolean billPaid;
}