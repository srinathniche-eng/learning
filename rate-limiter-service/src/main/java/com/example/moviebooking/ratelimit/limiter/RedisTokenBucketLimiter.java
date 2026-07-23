package com.example.moviebooking.ratelimit.limiter;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

/**
 * Token-bucket limiter whose state lives in Redis and whose refill-and-consume
 * step runs as a single atomic Lua script. Because the script is the only thing
 * that touches the bucket, many application instances can share one Redis and
 * still never double-spend a token.
 */
public class RedisTokenBucketLimiter implements RateLimiter {

    private static final String KEY_PREFIX = "rl:tb:";

    private final StringRedisTemplate redis;
    private final RedisScript<List> script;
    private final long capacity;
    private final long refillTokens;
    private final long refillPeriodMillis;
    private final Clock clock;

    public RedisTokenBucketLimiter(StringRedisTemplate redis, RedisScript<List> script,
                                   long capacity, long refillTokens,
                                   Duration refillPeriod, Clock clock) {
        this.redis = redis;
        this.script = script;
        this.capacity = capacity;
        this.refillTokens = refillTokens;
        this.refillPeriodMillis = Math.max(1, refillPeriod.toMillis());
        this.clock = clock;
    }

    @Override
    @SuppressWarnings("unchecked")
    public RateLimitResult tryAcquire(String key, int permits) {
        long now = clock.millis();
        List<Long> result = redis.execute(
                script,
                List.of(KEY_PREFIX + key),
                Long.toString(capacity),
                Long.toString(refillTokens),
                Long.toString(refillPeriodMillis),
                Long.toString(now),
                Integer.toString(permits));

        boolean allowed = result.get(0) == 1L;
        long remaining = result.get(1);
        Duration retryAfter = Duration.ofMillis(result.get(2));
        return new RateLimitResult(allowed, remaining, capacity, retryAfter);
    }

    @Override
    public RateLimitAlgorithm algorithm() {
        return RateLimitAlgorithm.TOKEN_BUCKET;
    }
}
