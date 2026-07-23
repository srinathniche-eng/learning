package com.example.moviebooking.ratelimit.limiter;

/**
 * The rate-limiting strategy in effect.
 *
 * <ul>
 *   <li>{@code TOKEN_BUCKET} — smooth, bursty-friendly limiting: a bucket
 *       refills at a steady rate and each request spends tokens.</li>
 *   <li>{@code SLIDING_WINDOW} — precise count of requests within a moving
 *       time window, avoiding the boundary spikes of a fixed window.</li>
 * </ul>
 */
public enum RateLimitAlgorithm {
    TOKEN_BUCKET,
    SLIDING_WINDOW
}
