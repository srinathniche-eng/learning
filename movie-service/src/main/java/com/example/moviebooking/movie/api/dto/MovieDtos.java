package com.example.moviebooking.movie.api.dto;

import com.example.moviebooking.movie.domain.Movie;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public final class MovieDtos {

    private MovieDtos() {
    }

    public record CreateMovieRequest(
            @NotBlank String title,
            String description,
            @Positive int durationMinutes) {
    }

    public record MovieResponse(Long id, String title, String description, int durationMinutes) {
        public static MovieResponse from(Movie m) {
            return new MovieResponse(m.getId(), m.getTitle(), m.getDescription(), m.getDurationMinutes());
        }
    }
}
