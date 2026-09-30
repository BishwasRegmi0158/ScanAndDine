package com.codeWithBishwash.scan_and_dine.entity.payment;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@ConfigurationProperties(prefix = "app.khalti")
@Validated
@Getter
@Setter
public class KhaltiProperties {

    @NotBlank
    private String baseUrl;      // https://dev.khalti.com/api/v2 (sandbox)

    @NotBlank
    private String secretKey;    // sandbox key from test-admin.khalti.com

    @NotBlank
    private String returnUrl;    // where Khalti sends the guest's browser after paying (must be under /api/public/)

    @NotBlank
    private String websiteUrl;   // shown to Khalti as your website
}