package com.example.moviebooking.ratelimit.limiter;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Token-bucket limiter backed by an in-process map.
 *
 * <p>Each key owns a bucket that refills continuously at {@code refillTokens per
 * refillPeriod} up to {@code capacity}. A request is admitted when the bucket
 * holds enough tokens, which lets short bursts through while bounding the
 * long-run average.
 *
 * <p>Concurrency: all refill-and-consume work happens inside
 * {@link ConcurrentHashMap#compute}, whose remapping function runs atomically
 * for a given key, so concurrent callers can never double-spend a token.
 */
public class InMemoryTokenBucketLimiter implements RateLimiter {

    private record Bucket(double tokens, long timestampMillis) {
    }

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final long capacity;
    private final double refillTokens;
    private final long refillPeriodMillis;
    private final Clock clock;

    public InMemoryTokenBucketLimiter(long capacity, long refillTokens,
                                      Duration refillPeriod, Clock clock) {
        this.capacity = capacity;
        this.refillTokens = refillTokens;
        this.refillPeriodMillis = Math.max(1, refillPeriod.toMillis());
        this.clock = clock;
    }

    @Override
    public RateLimitResult tryAcquire(String key, int permits) {
        RateLimitResult[] out = new RateLimitResult[1];
        buckets.compute(key, (k, current) -> {
            long now = clock.millis();
            double tokens;
            if (current == null) {
                tokens = capacity;
            } else {
                long elapsed = Math.max(0, now - current.timestampMillis());
                double refilled = (double) elapsed / refillPeriodMillis * refillTokens;
                tokens = Math.min(capacity, current.tokens() + refilled);
            }

            boolean allowed = tokens >= permits;
            Duration retryAfter = Duration.ZERO;
            if (allowed) {
                tokens -= permits;
            } else {
                double needed = permits - tokens;
                long retryMillis = (long) Math.ceil(needed / refillTokens * refillPeriodMillis);
                retryAfter = Duration.ofMillis(retryMillis);
            }
            out[0] = new RateLimitResult(allowed, (long) Math.floor(tokens), capacity, retryAfter);
            return new Bucket(tokens, now);
        });
        return out[0];
    }

    @Override
    public RateLimitAlgorithm algorithm() {
        return RateLimitAlgorithm.TOKEN_BUCKET;
    }
}
