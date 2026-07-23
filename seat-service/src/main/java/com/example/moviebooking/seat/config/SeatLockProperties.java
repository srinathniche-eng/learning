package com.example.moviebooking.seat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "seat.lock")
public class SeatLockProperties {

    /** How long a seat lock is held before it automatically expires. */
    private Duration ttl = Duration.ofSeconds(120);

    /** How often the background sweeper releases expired locks. */
    private Duration sweepInterval = Duration.ofSeconds(10);

    /** Default layout used when a show's seat map is auto-initialized. */
    private int defaultRows = 5;
    private int defaultSeatsPerRow = 10;

    public Duration getTtl() {
        return ttl;
    }

    public void setTtl(Duration ttl) {
        this.ttl = ttl;
    }

    public Duration getSweepInterval() {
        return sweepInterval;
    }

    public void setSweepInterval(Duration sweepInterval) {
        this.sweepInterval = sweepInterval;
    }

    public int getDefaultRows() {
        return defaultRows;
    }

    public void setDefaultRows(int defaultRows) {
        this.defaultRows = defaultRows;
    }

    public int getDefaultSeatsPerRow() {
        return defaultSeatsPerRow;
    }

    public void setDefaultSeatsPerRow(int defaultSeatsPerRow) {
        this.defaultSeatsPerRow = defaultSeatsPerRow;
    }
}
