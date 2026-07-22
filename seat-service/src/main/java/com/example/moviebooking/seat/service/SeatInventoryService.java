package com.example.moviebooking.seat.service;

import com.example.moviebooking.common.error.ErrorCode;
import com.example.moviebooking.common.exception.ConflictException;
import com.example.moviebooking.common.exception.ResourceNotFoundException;
import com.example.moviebooking.seat.config.SeatLockProperties;
import com.example.moviebooking.seat.domain.LockStatus;
import com.example.moviebooking.seat.domain.SeatLock;
import com.example.moviebooking.seat.domain.SeatStatus;
import com.example.moviebooking.seat.domain.ShowSeats;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Concurrency-safe, TTL-based seat locking held entirely in memory.
 *
 * <p>Correctness rests on two invariants:
 * <ul>
 *   <li>All reads/writes of a show's seat state happen while holding that
 *       show's {@link ReentrantLock}, so multi-seat acquisition is atomic and
 *       two concurrent requests can never both win the same seat.</li>
 *   <li>Expired locks are reclaimed both lazily (whenever a seat is inspected)
 *       and proactively (by a scheduled sweeper), so a crashed client can never
 *       hold a seat forever.</li>
 * </ul>
 */
@Service
public class SeatInventoryService {

    private static final Logger log = LoggerFactory.getLogger(SeatInventoryService.class);

    private final Map<Long, ShowSeats> shows = new ConcurrentHashMap<>();
    private final Map<String, SeatLock> locks = new ConcurrentHashMap<>();
    private final SeatLockProperties props;
    private final Clock clock;

    public SeatInventoryService(SeatLockProperties props, Clock clock) {
        this.props = props;
        this.clock = clock;
    }

    /** Explicitly initialize a show's seat map. Fails if already initialized. */
    public ShowSeats initialize(long showId, List<String> seatIds) {
        if (seatIds == null || seatIds.isEmpty()) {
            throw new ConflictException(ErrorCode.CONFLICT, "seatIds must not be empty");
        }
        ShowSeats created = new ShowSeats(showId, seatIds);
        ShowSeats existing = shows.putIfAbsent(showId, created);
        if (existing != null) {
            throw new ConflictException("Seat inventory for show " + showId + " already initialized");
        }
        log.info("Initialized {} seats for show {}", seatIds.size(), showId);
        return created;
    }

    private ShowSeats getOrCreate(long showId) {
        return shows.computeIfAbsent(showId, id -> {
            List<String> seatIds = defaultLayout();
            log.info("Auto-initializing show {} with default layout of {} seats", id, seatIds.size());
            return new ShowSeats(id, seatIds);
        });
    }

    private List<String> defaultLayout() {
        List<String> seatIds = new ArrayList<>();
        for (int row = 0; row < props.getDefaultRows(); row++) {
            char rowLabel = (char) ('A' + row);
            for (int seat = 1; seat <= props.getDefaultSeatsPerRow(); seat++) {
                seatIds.add("" + rowLabel + seat);
            }
        }
        return seatIds;
    }

    /**
     * Atomically lock every requested seat for the holder, or fail without
     * locking any of them.
     */
    public SeatLock lockSeats(long showId, List<String> seatIds, String holderId) {
        if (seatIds == null || seatIds.isEmpty()) {
            throw new ConflictException(ErrorCode.CONFLICT, "seatIds must not be empty");
        }
        ShowSeats show = getOrCreate(showId);
        ReentrantLock guard = show.lock();
        guard.lock();
        try {
            Instant now = clock.instant();
            reclaimExpiredLocked(show, now);

            List<String> unavailable = new ArrayList<>();
            for (String seatId : seatIds) {
                if (!show.hasSeat(seatId)) {
                    throw new ResourceNotFoundException(
                            "Seat '%s' does not exist for show %d".formatted(seatId, showId));
                }
                if (show.statusOf(seatId) != SeatStatus.AVAILABLE) {
                    unavailable.add(seatId);
                }
            }
            if (!unavailable.isEmpty()) {
                throw new ConflictException(ErrorCode.SEAT_UNAVAILABLE,
                        "Seats not available: " + unavailable);
            }

            String lockId = UUID.randomUUID().toString();
            Instant expiresAt = now.plus(props.getTtl());
            SeatLock seatLock = new SeatLock(lockId, showId, seatIds, holderId, expiresAt);
            for (String seatId : seatIds) {
                show.setStatus(seatId, SeatStatus.LOCKED);
                show.setOwningLock(seatId, lockId);
            }
            locks.put(lockId, seatLock);
            log.debug("Locked seats {} for holder {} on show {} (lock {}, expires {})",
                    seatIds, holderId, showId, lockId, expiresAt);
            return seatLock;
        } finally {
            guard.unlock();
        }
    }

    /** Promote a lock's seats to BOOKED. Idempotent for an already-confirmed lock. */
    public SeatLock confirm(String lockId) {
        SeatLock seatLock = requireLock(lockId);
        ShowSeats show = getOrCreate(seatLock.getShowId());
        ReentrantLock guard = show.lock();
        guard.lock();
        try {
            Instant now = clock.instant();
            if (seatLock.getStatus() == LockStatus.CONFIRMED) {
                return seatLock;
            }
            if (seatLock.isExpired(now)) {
                expireLocked(show, seatLock);
                throw new ConflictException(ErrorCode.LOCK_EXPIRED,
                        "Lock " + lockId + " expired before confirmation");
            }
            if (seatLock.getStatus() != LockStatus.ACTIVE) {
                throw new ConflictException(ErrorCode.LOCK_EXPIRED,
                        "Lock " + lockId + " is " + seatLock.getStatus() + " and cannot be confirmed");
            }
            for (String seatId : seatLock.getSeatIds()) {
                show.setStatus(seatId, SeatStatus.BOOKED);
                show.setOwningLock(seatId, null);
            }
            seatLock.setStatus(LockStatus.CONFIRMED);
            log.debug("Confirmed lock {} -> seats {} booked", lockId, seatLock.getSeatIds());
            return seatLock;
        } finally {
            guard.unlock();
        }
    }

    /** Release an active lock, returning its seats to AVAILABLE. Idempotent. */
    public void release(String lockId) {
        SeatLock seatLock = locks.get(lockId);
        if (seatLock == null) {
            // Releasing an unknown lock is a no-op: compensation paths must be
            // safe to retry, so we log rather than throw.
            log.warn("Release requested for unknown lock {}; treating as no-op", lockId);
            return;
        }
        ShowSeats show = getOrCreate(seatLock.getShowId());
        ReentrantLock guard = show.lock();
        guard.lock();
        try {
            if (seatLock.getStatus() == LockStatus.CONFIRMED) {
                throw new ConflictException(
                        "Lock " + lockId + " is already confirmed and cannot be released");
            }
            if (seatLock.getStatus() != LockStatus.ACTIVE) {
                return;
            }
            releaseSeatsLocked(show, seatLock);
            seatLock.setStatus(LockStatus.RELEASED);
            log.debug("Released lock {} -> seats {} available", lockId, seatLock.getSeatIds());
        } finally {
            guard.unlock();
        }
    }

    public Map<String, SeatStatus> seatMap(long showId) {
        ShowSeats show = getOrCreate(showId);
        ReentrantLock guard = show.lock();
        guard.lock();
        try {
            reclaimExpiredLocked(show, clock.instant());
            return show.snapshot();
        } finally {
            guard.unlock();
        }
    }

    public SeatLock getLock(String lockId) {
        return requireLock(lockId);
    }

    /** Proactively reclaim seats from expired locks across all shows. */
    public int sweepExpiredLocks() {
        int reclaimed = 0;
        Instant now = clock.instant();
        for (SeatLock seatLock : locks.values()) {
            if (!seatLock.isExpired(now)) {
                continue;
            }
            ShowSeats show = shows.get(seatLock.getShowId());
            if (show == null) {
                continue;
            }
            ReentrantLock guard = show.lock();
            guard.lock();
            try {
                if (seatLock.isExpired(clock.instant())) {
                    expireLocked(show, seatLock);
                    reclaimed++;
                }
            } finally {
                guard.unlock();
            }
        }
        if (reclaimed > 0) {
            log.info("Sweeper reclaimed {} expired seat lock(s)", reclaimed);
        }
        return reclaimed;
    }

    private void reclaimExpiredLocked(ShowSeats show, Instant now) {
        for (SeatLock seatLock : locks.values()) {
            if (seatLock.getShowId() == show.getShowId() && seatLock.isExpired(now)) {
                expireLocked(show, seatLock);
            }
        }
    }

    private void expireLocked(ShowSeats show, SeatLock seatLock) {
        releaseSeatsLocked(show, seatLock);
        seatLock.setStatus(LockStatus.EXPIRED);
    }

    private void releaseSeatsLocked(ShowSeats show, SeatLock seatLock) {
        for (String seatId : seatLock.getSeatIds()) {
            // Only revert seats this lock still owns; a seat may have been
            // re-locked by someone else after this lock expired.
            if (lockId(seatLock).equals(show.owningLockOf(seatId))
                    && show.statusOf(seatId) == SeatStatus.LOCKED) {
                show.setStatus(seatId, SeatStatus.AVAILABLE);
                show.setOwningLock(seatId, null);
            }
        }
    }

    private String lockId(SeatLock seatLock) {
        return seatLock.getLockId();
    }

    private SeatLock requireLock(String lockId) {
        SeatLock seatLock = locks.get(lockId);
        if (seatLock == null) {
            throw new ResourceNotFoundException("SeatLock", lockId);
        }
        return seatLock;
    }
}
