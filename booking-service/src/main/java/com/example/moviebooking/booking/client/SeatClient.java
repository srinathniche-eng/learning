package com.example.moviebooking.booking.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Component
public class SeatClient extends AbstractDownstreamClient {

    public SeatClient(@Qualifier("seatRestClient") RestClient restClient, ObjectMapper objectMapper) {
        super(restClient, "seat-service", objectMapper);
    }

    public record LockView(
            String lockId,
            long showId,
            List<String> seatIds,
            String holderId,
            String status,
            Instant expiresAt) {
    }

    /**
     * Not annotated with {@code @Retry}: acquiring a lock is not idempotent, so
     * blindly retrying a transport failure could leak a duplicate hold. The
     * booking saga treats a lock failure as terminal and compensates instead.
     */
    public LockView lockSeats(long showId, List<String> seatIds, String holderId) {
        return execute(() -> client.post()
                .uri("/api/shows/{showId}/locks", showId)
                .body(Map.of("seatIds", seatIds, "holderId", holderId))
                .retrieve()
                .body(LockView.class));
    }

    @Retry(name = "downstream")
    @CircuitBreaker(name = "downstream")
    public LockView confirm(String lockId) {
        return execute(() -> client.post()
                .uri("/api/locks/{lockId}/confirm", lockId)
                .retrieve()
                .body(LockView.class));
    }

    @Retry(name = "downstream")
    @CircuitBreaker(name = "downstream")
    public void release(String lockId) {
        execute(() -> client.post()
                .uri("/api/locks/{lockId}/release", lockId)
                .retrieve()
                .toBodilessEntity());
    }
}
