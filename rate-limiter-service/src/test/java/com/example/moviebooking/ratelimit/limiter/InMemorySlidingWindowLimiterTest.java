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

class InMemorySlidingWindowLimiterTest {

    @Test
    void allowsUpToLimitWithinWindow() {
        MutableClock clock = new MutableClock(Instant.parse("2025-01-01T00:00:00Z"));
        InMemorySlidingWindowLimiter limiter =
                new InMemorySlidingWindowLimiter(3, Duration.ofSeconds(10), clock);

        assertThat(limiter.tryAcquire("k").allowed()).isTrue();
        assertThat(limiter.tryAcquire("k").allowed()).isTrue();
        assertThat(limiter.tryAcquire("k").allowed()).isTrue();
        RateLimitResult denied = limiter.tryAcquire("k");
        assertThat(denied.allowed()).isFalse();
        assertThat(denied.remaining()).isZero();
    }

    @Test
    void oldEntriesLeaveWindowAndFreeCapacity() {
        MutableClock clock = new MutableClock(Instant.parse("2025-01-01T00:00:00Z"));
        InMemorySlidingWindowLimiter limiter =
                new InMemorySlidingWindowLimiter(2, Duration.ofSeconds(10), clock);

        assertThat(limiter.tryAcquire("k").allowed()).isTrue();
        assertThat(limiter.tryAcquire("k").allowed()).isTrue();
        assertThat(limiter.tryAcquire("k").allowed()).isFalse();

        // Slide past the first two requests; the window is empty again.
        clock.advance(Duration.ofSeconds(11));
        assertThat(limiter.tryAcquire("k").allowed()).isTrue();
        assertThat(limiter.tryAcquire("k").allowed()).isTrue();
        assertThat(limiter.tryAcquire("k").allowed()).isFalse();
    }

    @Test
    void retryAfterReflectsOldestEntryExpiry() {
        MutableClock clock = new MutableClock(Instant.parse("2025-01-01T00:00:00Z"));
        InMemorySlidingWindowLimiter limiter =
                new InMemorySlidingWindowLimiter(1, Duration.ofSeconds(10), clock);

        assertThat(limiter.tryAcquire("k").allowed()).isTrue();
        clock.advance(Duration.ofSeconds(4));
        RateLimitResult denied = limiter.tryAcquire("k");
        assertThat(denied.allowed()).isFalse();
        // Oldest entry (t=0) leaves the 10s window at t=10, i.e. 6s from now.
        assertThat(denied.retryAfter()).isEqualTo(Duration.ofSeconds(6));
    }

    @Test
    void neverAdmitsMoreThanLimitUnderConcurrency() throws Exception {
        InMemorySlidingWindowLimiter limiter =
                new InMemorySlidingWindowLimiter(10, Duration.ofHours(1), Clock.systemUTC());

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

        assertThat(allowed.get()).isEqualTo(10);
    }
}
