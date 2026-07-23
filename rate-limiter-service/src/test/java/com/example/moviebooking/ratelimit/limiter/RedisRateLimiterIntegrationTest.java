package com.example.moviebooking.ratelimit.limiter;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the atomic Lua limiters against a real Redis. The container (and
 * therefore this whole class) self-disables when Docker is unavailable, so CI
 * without Docker stays green while local/CI-with-Docker runs get full coverage.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {
        "ratelimit.backend=redis",
        "ratelimit.algorithm=TOKEN_BUCKET",
        "ratelimit.capacity=3",
        "ratelimit.refill-tokens=1",
        "ratelimit.refill-period=PT1H"
})
class RedisRateLimiterIntegrationTest {

    @Container
    static final GenericContainer<?> REDIS =
            new GenericContainer<>(DockerImageName.parse("redis:7-alpine")).withExposedPorts(6379);

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
    }

    @Autowired
    private RateLimiter tokenBucketLimiter;

    @Autowired
    private StringRedisTemplate redis;

    @Test
    void redisTokenBucketEnforcesCapacityAtomically() {
        String key = "tb-" + System.nanoTime();
        for (int i = 0; i < 3; i++) {
            assertThat(tokenBucketLimiter.tryAcquire(key).allowed()).as("request %d", i).isTrue();
        }
        RateLimitResult denied = tokenBucketLimiter.tryAcquire(key);
        assertThat(denied.allowed()).isFalse();
        assertThat(denied.remaining()).isZero();
        assertThat(denied.retryAfter()).isPositive();
    }

    @Test
    void redisSlidingWindowEnforcesLimit() {
        RedisScript<List> script = slidingWindowScript();
        RedisSlidingWindowLimiter limiter =
                new RedisSlidingWindowLimiter(redis, script, 2, Duration.ofHours(1), Clock.systemUTC());

        String key = "sw-" + System.nanoTime();
        assertThat(limiter.tryAcquire(key).allowed()).isTrue();
        assertThat(limiter.tryAcquire(key).allowed()).isTrue();

        RateLimitResult denied = limiter.tryAcquire(key);
        assertThat(denied.allowed()).isFalse();
        assertThat(denied.remaining()).isZero();
    }

    @SuppressWarnings("rawtypes")
    private RedisScript<List> slidingWindowScript() {
        DefaultRedisScript<List> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("scripts/sliding_window.lua"));
        script.setResultType(List.class);
        return script;
    }
}
