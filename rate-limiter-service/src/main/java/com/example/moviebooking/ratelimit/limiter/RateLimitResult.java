package com.example.moviebooking.ratelimit.limiter;

import java.time.Duration;

/**
 * Outcome of a single rate-limit check.
 *
 * @param allowed    whether the request may proceed
 * @param remaining  tokens/requests left in the current window after this call
 * @param limit      the ceiling (bucket capacity or window limit)
 * @param retryAfter how long the caller should wait before the request would
 *                   succeed; {@link Duration#ZERO} when {@code allowed}
 */
public record RateLimitResult(boolean allowed, long remaining, long limit, Duration retryAfter) {

    public static RateLimitResult allow(long remaining, long limit) {
        return new RateLimitResult(true, remaining, limit, Duration.ZERO);
    }

    public static RateLimitResult deny(long remaining, long limit, Duration retryAfter) {
        return new RateLimitResult(false, remaining, limit, retryAfter);
    }
}
