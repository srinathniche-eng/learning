package com.example.moviebooking.ratelimit.limiter;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sliding-window-log limiter backed by an in-process map.
 *
 * <p>Each key keeps the timestamps of its recent requests. On every call,
 * timestamps older than the window are evicted and the request is admitted only
 * if the surviving count plus the requested permits stays within {@code limit}.
 * Unlike a fixed window this cannot be gamed at the boundary (e.g. a full
 * window's worth of traffic just before and just after a reset).
 *
 * <p>Concurrency: the prune-and-append step runs inside
 * {@link ConcurrentHashMap#compute}, atomic per key, so the count can never
 * overshoot the limit under concurrent access.
 */
public class InMemorySlidingWindowLimiter implements RateLimiter {

    private final Map<String, Deque<Long>> log = new ConcurrentHashMap<>();
    private final long limit;
    private final long windowMillis;
    private final Clock clock;

    public InMemorySlidingWindowLimiter(long limit, Duration window, Clock clock) {
        this.limit = limit;
        this.windowMillis = Math.max(1, window.toMillis());
        this.clock = clock;
    }

    @Override
    public RateLimitResult tryAcquire(String key, int permits) {
        RateLimitResult[] out = new RateLimitResult[1];
        log.compute(key, (k, timestamps) -> {
            Deque<Long> window = timestamps == null ? new ArrayDeque<>() : timestamps;
            long now = clock.millis();
            long boundary = now - windowMillis;
            while (!window.isEmpty() && window.peekFirst() <= boundary) {
                window.pollFirst();
            }

            boolean allowed = window.size() + permits <= limit;
            if (allowed) {
                for (int i = 0; i < permits; i++) {
                    window.addLast(now);
                }
            }

            long remaining = Math.max(0, limit - window.size());
            Duration retryAfter = Duration.ZERO;
            if (!allowed && !window.isEmpty()) {
                long freesAt = window.peekFirst() + windowMillis;
                retryAfter = Duration.ofMillis(Math.max(0, freesAt - now));
            }
            out[0] = new RateLimitResult(allowed, remaining, limit, retryAfter);
            return window;
        });
        return out[0];
    }

    @Override
    public RateLimitAlgorithm algorithm() {
        return RateLimitAlgorithm.SLIDING_WINDOW;
    }
}
