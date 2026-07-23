package com.example.moviebooking.ratelimit.limiter;

/**
 * A keyed rate limiter. Each {@code key} (an API key, user id, client IP, ...)
 * has its own independent budget.
 *
 * <p>Implementations must be safe under concurrent access: two threads calling
 * {@link #tryAcquire} for the same key at the same instant must never both be
 * allowed beyond the configured limit. In-memory implementations achieve this
 * with atomic per-key updates; the Redis implementations push the whole
 * read-modify-write into a single atomic Lua script so the guarantee holds
 * across many application instances sharing one Redis.
 */
public interface RateLimiter {

    /** Attempt to consume {@code permits} from {@code key}'s budget. */
    RateLimitResult tryAcquire(String key, int permits);

    /** Attempt to consume a single permit. */
    default RateLimitResult tryAcquire(String key) {
        return tryAcquire(key, 1);
    }

    RateLimitAlgorithm algorithm();
}
