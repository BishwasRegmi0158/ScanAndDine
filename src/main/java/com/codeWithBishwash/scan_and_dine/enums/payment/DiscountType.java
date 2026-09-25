package com.codeWithBishwash.scan_and_dine.enums.payment;

public enum DiscountType {
    FLAT_AMOUNT, // staff enters a fixed currency amount, e.g. Rs. 50 off
    PERCENTAGE   // staff enters a %, e.g. 10% off — resolved to a currency amount immediately and frozen
}
