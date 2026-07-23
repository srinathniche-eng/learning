package com.example.moviebooking.ratelimit.limiter;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryTokenBucketLimiterTest {

    @Test
    void allowsUpToCapacityThenDenies() {
        MutableClock clock = new MutableClock(Instant.parse("2025-01-01T00:00:00Z"));
        // Capacity 5, refills 1/sec. No time passes, so only the initial 5 are available.
        InMemoryTokenBucketLimiter limiter =
                new InMemoryTokenBucketLimiter(5, 1, Duration.ofSeconds(1), clock);

        for (int i = 0; i < 5; i++) {
            assertThat(limiter.tryAcquire("k").allowed()).as("request %d", i).isTrue();
        }
        RateLimitResult denied = limiter.tryAcquire("k");
        assertThat(denied.allowed()).isFalse();
        assertThat(denied.remaining()).isZero();
        assertThat(denied.retryAfter()).isEqualTo(Duration.ofSeconds(1));
    }

    @Test
    void refillsOverTime() {
        MutableClock clock = new MutableClock(Instant.parse("2025-01-01T00:00:00Z"));
        InMemoryTokenBucketLimiter limiter =
                new InMemoryTokenBucketLimiter(5, 1, Duration.ofSeconds(1), clock);

        for (int i = 0; i < 5; i++) {
            limiter.tryAcquire("k");
        }
        assertThat(limiter.tryAcquire("k").allowed()).isFalse();

        clock.advance(Duration.ofSeconds(2)); // 2 tokens refill
        assertThat(limiter.tryAcquire("k").allowed()).isTrue();
        assertThat(limiter.tryAcquire("k").allowed()).isTrue();
        assertThat(limiter.tryAcquire("k").allowed()).isFalse();
    }

    @Test
    void keysAreIndependent() {
        MutableClock clock = new MutableClock(Instant.parse("2025-01-01T00:00:00Z"));
        InMemoryTokenBucketLimiter limiter =
                new InMemoryTokenBucketLimiter(1, 1, Duration.ofSeconds(1), clock);

        assertThat(limiter.tryAcquire("alice").allowed()).isTrue();
        assertThat(limiter.tryAcquire("alice").allowed()).isFalse();
        assertThat(limiter.tryAcquire("bob").allowed()).isTrue();
    }

    @Test
    void neverAdmitsMoreThanCapacityUnderConcurrency() throws Exception {
        // Refill period far longer than the test, so capacity is the hard ceiling.
        InMemoryTokenBucketLimiter limiter =
                new InMemoryTokenBucketLimiter(20, 1, Duration.ofHours(1), Clock.systemUTC());

        int threads = 100;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger allowed = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    if (limiter.tryAcquire("shared").allowed()) {
                        allowed.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        start.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).isTrue();

        assertThat(allowed.get()).isEqualTo(20);
    }
}
