package com.example.moviebooking.ratelimit.limiter;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * Sliding-window-log limiter whose per-key request log lives in a Redis sorted
 * set. Eviction, counting and insertion run as one atomic Lua script, so the
 * request count cannot overshoot the limit even when many application instances
 * hit the same key concurrently.
 */
public class RedisSlidingWindowLimiter implements RateLimiter {

    private static final String KEY_PREFIX = "rl:sw:";

    private final StringRedisTemplate redis;
    private final RedisScript<List> script;
    private final long limit;
    private final long windowMillis;
    private final Clock clock;

    public RedisSlidingWindowLimiter(StringRedisTemplate redis, RedisScript<List> script,
                                     long limit, Duration window, Clock clock) {
        this.redis = redis;
        this.script = script;
        this.limit = limit;
        this.windowMillis = Math.max(1, window.toMillis());
        this.clock = clock;
    }

    @Override
    @SuppressWarnings("unchecked")
    public RateLimitResult tryAcquire(String key, int permits) {
        long now = clock.millis();
        List<Long> result = redis.execute(
                script,
                List.of(KEY_PREFIX + key),
                Long.toString(windowMillis),
                Long.toString(limit),
                Long.toString(now),
                Integer.toString(permits),
                UUID.randomUUID().toString());

        boolean allowed = result.get(0) == 1L;
        long remaining = result.get(1);
        Duration retryAfter = Duration.ofMillis(result.get(2));
        return new RateLimitResult(allowed, remaining, limit, retryAfter);
    }

    @Override
    public RateLimitAlgorithm algorithm() {
        return RateLimitAlgorithm.SLIDING_WINDOW;
    }
}
