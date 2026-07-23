package com.example.moviebooking.seat.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically reclaims expired seat locks so seats never stay stuck after a
 * client abandons a booking. This is a safety net; locks are also reclaimed
 * lazily on access.
 */
@Component
public class SeatLockSweeper {

    private final SeatInventoryService inventory;

    public SeatLockSweeper(SeatInventoryService inventory) {
        this.inventory = inventory;
    }

    @Scheduled(fixedRateString = "${seat.lock.sweep-interval}")
    public void sweep() {
        inventory.sweepExpiredLocks();
    }
}
