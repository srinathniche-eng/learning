package com.example.moviebooking.ratelimit.config;

import com.example.moviebooking.ratelimit.limiter.RateLimiter;
import com.example.moviebooking.ratelimit.limiter.RedisSlidingWindowLimiter;
import com.example.moviebooking.ratelimit.limiter.RedisTokenBucketLimiter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Clock;
import java.util.List;

/**
 * Distributed limiter wiring, active only when {@code ratelimit.backend=redis}.
 * The limiter state and the atomic decision both live in Redis via Lua scripts,
 * so every application instance enforces one shared budget.
 */
@Configuration
@ConditionalOnProperty(name = "ratelimit.backend", havingValue = "redis")
public class RedisRateLimitConfig {

    @Bean
    @SuppressWarnings("rawtypes")
    public RedisScript<List> tokenBucketScript() {
        DefaultRedisScript<List> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("scripts/token_bucket.lua"));
        script.setResultType(List.class);
        return script;
    }

    @Bean
    @SuppressWarnings("rawtypes")
    public RedisScript<List> slidingWindowScript() {
        DefaultRedisScript<List> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("scripts/sliding_window.lua"));
        script.setResultType(List.class);
        return script;
    }

    @Bean
    @SuppressWarnings("rawtypes")
    public RateLimiter redisRateLimiter(RateLimitProperties props,
                                        StringRedisTemplate redis,
                                        RedisScript<List> tokenBucketScript,
                                        RedisScript<List> slidingWindowScript,
                                        Clock clock) {
        return switch (props.getAlgorithm()) {
            case TOKEN_BUCKET -> new RedisTokenBucketLimiter(
                    redis, tokenBucketScript, props.getCapacity(), props.getRefillTokens(),
                    props.getRefillPeriod(), clock);
            case SLIDING_WINDOW -> new RedisSlidingWindowLimiter(
                    redis, slidingWindowScript, props.getLimit(), props.getWindow(), clock);
        };
    }
}
