package com.codeWithBishwash.scan_and_dine.dto.payment;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record KhaltiLookupApiResponse(
        String pidx,
        @JsonProperty("total_amount") Long totalAmount,
        String status, // Completed, Pending, Initiated, Expired, User canceled, Refunded, Partially Refunded
        @JsonProperty("transaction_id") String transactionId) {
}