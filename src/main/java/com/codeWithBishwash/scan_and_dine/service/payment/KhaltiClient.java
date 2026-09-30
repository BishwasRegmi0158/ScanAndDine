package com.codeWithBishwash.scan_and_dine.service.payment;

import com.codeWithBishwash.scan_and_dine.dto.payment.KhaltiInitiateApiResponse;
import com.codeWithBishwash.scan_and_dine.dto.payment.KhaltiLookupApiResponse;
import com.codeWithBishwash.scan_and_dine.entity.payment.KhaltiProperties;
import com.codeWithBishwash.scan_and_dine.exception.PaymentGatewayException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

// Talks to Khalti only: no business rules, no database.
@Component
@Slf4j
public class KhaltiClient {

    private final RestClient restClient;
    private final KhaltiProperties properties;

    public KhaltiClient(KhaltiProperties properties) {
        this.properties = properties;

        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(15));

        this.restClient = RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Key " + properties.getSecretKey())
                .build();
    }

    public KhaltiInitiateApiResponse initiate(long amountPaisa, String purchaseOrderId, String purchaseOrderName) {
        Map<String, Object> body = Map.of(
                "return_url", properties.getReturnUrl(),
                "website_url", properties.getWebsiteUrl(),
                "amount", amountPaisa,
                "purchase_order_id", purchaseOrderId,
                "purchase_order_name", purchaseOrderName);

        KhaltiInitiateApiResponse response = call("initiate", () -> restClient.post()
                .uri("/epayment/initiate/")
                .body(body)
                .retrieve()
                .body(KhaltiInitiateApiResponse.class));

        if (response == null || response.pidx() == null || response.paymentUrl() == null) {
            log.error("Khalti initiate returned an incomplete response");
            throw new PaymentGatewayException("Khalti returned an unexpected response. Please try again.");
        }
        return response;
    }

    public KhaltiLookupApiResponse lookup(String pidx) {
        KhaltiLookupApiResponse response = call("lookup", () -> restClient.post()
                .uri("/epayment/lookup/")
                .body(Map.of("pidx", pidx))
                .retrieve()
                .body(KhaltiLookupApiResponse.class));

        if (response == null) {
            throw new PaymentGatewayException("Khalti returned an empty response. Please try again.");
        }
        return response;
    }

    private <T> T call(String operation, java.util.function.Supplier<T> request) {
        try {
            return request.get();
        } catch (RestClientResponseException e) {
            // Khalti's error body explains validation problems: log it, never show it to guests.
            log.warn("Khalti {} rejected: status={}, body={}", operation, e.getStatusCode(), e.getResponseBodyAsString());
            throw new PaymentGatewayException("Khalti could not process the request. Please try again.");
        } catch (RestClientException e) {
            log.error("Khalti {} unreachable: {}", operation, e.getMessage());
            throw new PaymentGatewayException("Could not reach Khalti. Please try again in a moment.");
        }
    }
}