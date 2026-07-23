package com.example.moviebooking.ratelimit.api.dto;

import com.example.moviebooking.ratelimit.limiter.RateLimitAlgorithm;
import com.example.moviebooking.ratelimit.limiter.RateLimitResult;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public final class RateLimitDtos {

    private RateLimitDtos() {
    }

    public record CheckRequest(
            @NotBlank String key,
            @Positive Integer permits) {

        public int permitsOrDefault() {
            return permits == null ? 1 : permits;
        }
    }

    public record CheckResponse(
            boolean allowed,
            long limit,
            long remaining,
            long retryAfterMillis,
            RateLimitAlgorithm algorithm) {

        public static CheckResponse from(RateLimitResult result, RateLimitAlgorithm algorithm) {
            return new CheckResponse(result.allowed(), result.limit(), result.remaining(),
                    result.retryAfter().toMillis(), algorithm);
        }
    }
}
