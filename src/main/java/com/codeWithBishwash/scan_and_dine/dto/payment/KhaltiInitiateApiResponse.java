package com.codeWithBishwash.scan_and_dine.dto.payment;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record KhaltiInitiateApiResponse(
        String pidx,
        @JsonProperty("payment_url") String paymentUrl,
        @JsonProperty("expires_at") String expiresAt,
        @JsonProperty("expires_in") Long expiresIn) {
}