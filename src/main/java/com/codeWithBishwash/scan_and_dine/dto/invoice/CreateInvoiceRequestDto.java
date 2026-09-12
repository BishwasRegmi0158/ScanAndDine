package com.codeWithBishwash.scan_and_dine.dto.invoice;

import lombok.Getter;

import java.math.BigDecimal;

@Getter
public class CreateInvoiceRequestDto {
    private BigDecimal amount; // optional — falls back to the plan's price if omitted
}