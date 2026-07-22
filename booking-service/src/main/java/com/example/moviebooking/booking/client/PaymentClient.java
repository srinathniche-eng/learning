package com.example.moviebooking.booking.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Component
public class PaymentClient extends AbstractDownstreamClient {

    public PaymentClient(@Qualifier("paymentRestClient") RestClient restClient,
                         ObjectMapper objectMapper) {
        super(restClient, "payment-service", objectMapper);
    }

    public record PaymentView(
            String id,
            String bookingId,
            BigDecimal amount,
            String currency,
            String status,
            Instant createdAt) {
    }

    /**
     * Retrying is safe here because we always send an {@code Idempotency-Key};
     * the payment service replays the original result instead of double-charging.
     */
    @Retry(name = "downstream")
    @CircuitBreaker(name = "downstream")
    public PaymentView charge(String bookingId, BigDecimal amount, String currency,
                              String cardNumber, boolean forceDecline, String idempotencyKey) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("bookingId", bookingId);
        payload.put("amount", amount);
        payload.put("currency", currency);
        payload.put("cardNumber", cardNumber);
        payload.put("forceDecline", forceDecline);
        return execute(() -> client.post()
                .uri("/api/payments")
                .header("Idempotency-Key", idempotencyKey)
                .body(payload)
                .retrieve()
                .body(PaymentView.class));
    }

    @Retry(name = "downstream")
    @CircuitBreaker(name = "downstream")
    public PaymentView refund(String paymentId) {
        return execute(() -> client.post()
                .uri("/api/payments/{id}/refund", paymentId)
                .retrieve()
                .body(PaymentView.class));
    }
}
