package com.example.moviebooking.seat.service;

import com.example.moviebooking.common.exception.ConflictException;
import com.example.moviebooking.seat.config.SeatLockProperties;
import com.example.moviebooking.seat.domain.LockStatus;
import com.example.moviebooking.seat.domain.SeatLock;
import com.example.moviebooking.seat.domain.SeatStatus;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SeatInventoryServiceTest {

    private SeatLockProperties props() {
        SeatLockProperties p = new SeatLockProperties();
        p.setTtl(Duration.ofSeconds(120));
        p.setDefaultRows(2);
        p.setDefaultSeatsPerRow(5);
        return p;
    }

    @Test
    void onlyOneConcurrentRequestWinsTheSameSeat() throws Exception {
        SeatInventoryService service = new SeatInventoryService(props(), java.time.Clock.systemUTC());
        long showId = 1L;
        service.initialize(showId, List.of("A1", "A2", "A3"));

        int threads = 50;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            final String holder = "h" + i;
            pool.submit(() -> {
                try {
                    start.await();
                    service.lockSeats(showId, List.of("A1"), holder);
                    successes.incrementAndGet();
                } catch (ConflictException e) {
                    conflicts.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        start.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).isTrue();

        assertThat(successes.get()).isEqualTo(1);
        assertThat(conflicts.get()).isEqualTo(threads - 1);
        assertThat(service.seatMap(showId).get("A1")).isEqualTo(SeatStatus.LOCKED);
    }

    @Test
    void multiSeatLockIsAllOrNothing() {
        SeatInventoryService service = new SeatInventoryService(props(), java.time.Clock.systemUTC());
        long showId = 2L;
        service.initialize(showId, List.of("A1", "A2", "A3"));
        service.lockSeats(showId, List.of("A2"), "someone");

        assertThatThrownBy(() -> service.lockSeats(showId, List.of("A1", "A2", "A3"), "me"))
                .isInstanceOf(ConflictException.class);

        // No partial locking: A1 and A3 must remain available.
        var map = service.seatMap(showId);
        assertThat(map.get("A1")).isEqualTo(SeatStatus.AVAILABLE);
        assertThat(map.get("A3")).isEqualTo(SeatStatus.AVAILABLE);
    }

    @Test
    void expiredLockIsReclaimedAndSeatBecomesLockableAgain() {
        MutableClock clock = new MutableClock(Instant.parse("2025-01-01T00:00:00Z"));
        SeatLockProperties props = props();
        props.setTtl(Duration.ofSeconds(30));
        SeatInventoryService service = new SeatInventoryService(props, clock);
        long showId = 3L;
        service.initialize(showId, List.of("A1"));

        SeatLock first = service.lockSeats(showId, List.of("A1"), "holder-1");
        assertThat(first.getStatus()).isEqualTo(LockStatus.ACTIVE);

        clock.advance(Duration.ofSeconds(31));
        assertThat(service.sweepExpiredLocks()).isEqualTo(1);
        assertThat(service.seatMap(showId).get("A1")).isEqualTo(SeatStatus.AVAILABLE);

        // The seat can now be locked by a different holder.
        SeatLock second = service.lockSeats(showId, List.of("A1"), "holder-2");
        assertThat(second.getHolderId()).isEqualTo("holder-2");
    }

    @Test
    void confirmingAnExpiredLockFails() {
        MutableClock clock = new MutableClock(Instant.parse("2025-01-01T00:00:00Z"));
        SeatLockProperties props = props();
        props.setTtl(Duration.ofSeconds(30));
        SeatInventoryService service = new SeatInventoryService(props, clock);
        long showId = 4L;
        service.initialize(showId, List.of("A1"));

        SeatLock lock = service.lockSeats(showId, List.of("A1"), "holder");
        clock.advance(Duration.ofSeconds(31));

        assertThatThrownBy(() -> service.confirm(lock.getLockId()))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void confirmBooksSeatsAndReleaseIsIdempotent() {
        SeatInventoryService service = new SeatInventoryService(props(), java.time.Clock.systemUTC());
        long showId = 5L;
        service.initialize(showId, List.of("A1", "A2"));

        SeatLock lock = service.lockSeats(showId, List.of("A1", "A2"), "holder");
        service.confirm(lock.getLockId());
        assertThat(service.seatMap(showId).get("A1")).isEqualTo(SeatStatus.BOOKED);

        // Releasing an unknown lock must be a safe no-op.
        service.release("does-not-exist");
    }
}
