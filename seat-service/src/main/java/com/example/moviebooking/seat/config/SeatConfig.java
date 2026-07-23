package com.example.moviebooking.seat.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class SeatConfig {

    /** Injectable clock so lock-expiry logic is deterministic under test. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
