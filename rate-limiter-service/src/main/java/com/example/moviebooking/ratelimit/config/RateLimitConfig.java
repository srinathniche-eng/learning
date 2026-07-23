package com.example.moviebooking.ratelimit.config;

import com.example.moviebooking.ratelimit.limiter.InMemorySlidingWindowLimiter;
import com.example.moviebooking.ratelimit.limiter.InMemoryTokenBucketLimiter;
import com.example.moviebooking.ratelimit.limiter.RateLimiter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Wires the active {@link RateLimiter}. The in-memory implementation is the
 * default; set {@code ratelimit.backend=redis} to swap in the distributed one
 * (see {@link RedisRateLimitConfig}). The chosen algorithm is selected from
 * {@link RateLimitProperties#getAlgorithm()}.
 */
@Configuration
public class RateLimitConfig {

    /** Injectable clock so limiter windows are deterministic under test. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    @ConditionalOnProperty(name = "ratelimit.backend", havingValue = "memory", matchIfMissing = true)
    public RateLimiter inMemoryRateLimiter(RateLimitProperties props, Clock clock) {
        return switch (props.getAlgorithm()) {
            case TOKEN_BUCKET -> new InMemoryTokenBucketLimiter(
                    props.getCapacity(), props.getRefillTokens(), props.getRefillPeriod(), clock);
            case SLIDING_WINDOW -> new InMemorySlidingWindowLimiter(
                    props.getLimit(), props.getWindow(), clock);
        };
    }
}
