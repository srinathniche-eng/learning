package com.example.moviebooking.seat.domain;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

/**
 * All seat state for a single show. The {@link ReentrantLock} guards every read
 * and mutation of {@link #status}/{@link #owningLockId}, which is what makes
 * multi-seat lock acquisition atomic (all-or-nothing) under concurrency.
 */
public class ShowSeats {

    private final long showId;
    private final Map<String, SeatStatus> status = new LinkedHashMap<>();
    private final Map<String, String> owningLockId = new LinkedHashMap<>();
    private final ReentrantLock lock = new ReentrantLock();

    public ShowSeats(long showId, Iterable<String> seatIds) {
        this.showId = showId;
        for (String seatId : seatIds) {
            status.put(seatId, SeatStatus.AVAILABLE);
        }
    }

    public long getShowId() {
        return showId;
    }

    public ReentrantLock lock() {
        return lock;
    }

    public boolean hasSeat(String seatId) {
        return status.containsKey(seatId);
    }

    public SeatStatus statusOf(String seatId) {
        return status.get(seatId);
    }

    public void setStatus(String seatId, SeatStatus newStatus) {
        status.put(seatId, newStatus);
    }

    public void setOwningLock(String seatId, String lockId) {
        if (lockId == null) {
            owningLockId.remove(seatId);
        } else {
            owningLockId.put(seatId, lockId);
        }
    }

    public String owningLockOf(String seatId) {
        return owningLockId.get(seatId);
    }

    /** Snapshot of seat -> status; callers must already hold {@link #lock()}. */
    public Map<String, SeatStatus> snapshot() {
        return new LinkedHashMap<>(status);
    }
}
