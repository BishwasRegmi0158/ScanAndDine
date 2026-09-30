package com.codeWithBishwash.scan_and_dine.enums.payment;

public enum PaymentTransactionStatus {
    INITIATED,        // link created, waiting for the guest to pay
    COMPLETED,        // Khalti confirmed it and the bill was marked PAID
    CANCELLED,        // guest backed out on Khalti's page
    EXPIRED,          // link expired unpaid
    REVIEW_REQUIRED   // money may have moved but the bill was NOT marked paid (amount mismatch, already paid, refund) - staff must look
}