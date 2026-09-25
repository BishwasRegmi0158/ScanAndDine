package com.codeWithBishwash.scan_and_dine.dto.bill;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CashPaymentRequestDto {

    @NotNull
    @Positive
    private Long amountTendered; // what the customer physically handed over, minor units
    // Service validates amountTendered >= bill.total (else "insufficient amount"),
    // sets bill.paidAmount = bill.total (NOT amountTendered), and returns changeDue
    // = amountTendered - bill.total in the response. changeDue is never persisted —
    // it has no meaning once the cash drawer closes.
}