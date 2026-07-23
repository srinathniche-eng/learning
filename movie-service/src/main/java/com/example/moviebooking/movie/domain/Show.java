package com.example.moviebooking.movie.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * A single screening of a {@link Movie}. Owns the seat capacity and base price
 * that the seat- and booking-services rely on.
 */
@Entity
@Table(name = "shows")
public class Show {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long movieId;

    @Column(nullable = false)
    private String screen;

    @Column(nullable = false)
    private Instant startsAt;

    @Column(nullable = false)
    private int totalSeats;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal basePrice;

    protected Show() {
    }

    public Show(Long movieId, String screen, Instant startsAt, int totalSeats, BigDecimal basePrice) {
        this.movieId = movieId;
        this.screen = screen;
        this.startsAt = startsAt;
        this.totalSeats = totalSeats;
        this.basePrice = basePrice;
    }

    public Long getId() {
        return id;
    }

    public Long getMovieId() {
        return movieId;
    }

    public String getScreen() {
        return screen;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public int getTotalSeats() {
        return totalSeats;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }
}
