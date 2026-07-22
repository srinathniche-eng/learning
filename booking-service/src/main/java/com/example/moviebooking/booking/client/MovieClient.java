package com.example.moviebooking.booking.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Instant;

@Component
public class MovieClient extends AbstractDownstreamClient {

    public MovieClient(@Qualifier("movieRestClient") RestClient restClient, ObjectMapper objectMapper) {
        super(restClient, "movie-service", objectMapper);
    }

    public record ShowView(
            Long id,
            Long movieId,
            String screen,
            Instant startsAt,
            int totalSeats,
            BigDecimal basePrice) {
    }

    @Retry(name = "downstream")
    @CircuitBreaker(name = "downstream")
    public ShowView getShow(long showId) {
        return execute(() -> client.get()
                .uri("/api/shows/{id}", showId)
                .retrieve()
                .body(ShowView.class));
    }
}
