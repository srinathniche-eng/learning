package com.example.moviebooking.ratelimit.config;

import com.example.moviebooking.ratelimit.limiter.RateLimitAlgorithm;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Tunables for the active rate limiter. The token-bucket fields
 * ({@code capacity}, {@code refillTokens}, {@code refillPeriod}) apply when
 * {@code algorithm=TOKEN_BUCKET}; the sliding-window fields ({@code limit},
 * {@code window}) apply when {@code algorithm=SLIDING_WINDOW}.
 */
@ConfigurationProperties(prefix = "ratelimit")
public class RateLimitProperties {

    /** Which limiting algorithm to use. */
    private RateLimitAlgorithm algorithm = RateLimitAlgorithm.TOKEN_BUCKET;

    /** Where limiter state lives: {@code memory} (single instance) or {@code redis} (distributed). */
    private Backend backend = Backend.MEMORY;

    // --- Token bucket ---
    /** Maximum tokens the bucket can hold (the largest burst allowed). */
    private long capacity = 20;
    /** Tokens replenished every {@link #refillPeriod}. */
    private long refillTokens = 10;
    /** How often {@link #refillTokens} are added. */
    private Duration refillPeriod = Duration.ofSeconds(1);

    // --- Sliding window ---
    /** Maximum requests permitted within {@link #window}. */
    private long limit = 10;
    /** Length of the sliding window. */
    private Duration window = Duration.ofSeconds(1);

    public enum Backend {
        MEMORY, REDIS
    }

    public RateLimitAlgorithm getAlgorithm() {
        return algorithm;
    }

    public void setAlgorithm(RateLimitAlgorithm algorithm) {
        this.algorithm = algorithm;
    }

    public Backend getBackend() {
        return backend;
    }

    public void setBackend(Backend backend) {
        this.backend = backend;
    }

    public long getCapacity() {
        return capacity;
    }

    public void setCapacity(long capacity) {
        this.capacity = capacity;
    }

    public long getRefillTokens() {
        return refillTokens;
    }

    public void setRefillTokens(long refillTokens) {
        this.refillTokens = refillTokens;
    }

    public Duration getRefillPeriod() {
        return refillPeriod;
    }

    public void setRefillPeriod(Duration refillPeriod) {
        this.refillPeriod = refillPeriod;
    }

    public long getLimit() {
        return limit;
    }

    public void setLimit(long limit) {
        this.limit = limit;
    }

    public Duration getWindow() {
        return window;
    }

    public void setWindow(Duration window) {
        this.window = window;
    }
}
