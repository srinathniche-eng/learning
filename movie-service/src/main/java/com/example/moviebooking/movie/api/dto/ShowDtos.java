package com.example.moviebooking.movie.api.dto;

import com.example.moviebooking.movie.domain.Show;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;

public final class ShowDtos {

    private ShowDtos() {
    }

    public record CreateShowRequest(
            @NotNull Long movieId,
            @NotBlank String screen,
            @NotNull @Future Instant startsAt,
            @Min(1) int totalSeats,
            @NotNull @Positive BigDecimal basePrice) {
    }

    public record ShowResponse(
            Long id,
            Long movieId,
            String screen,
            Instant startsAt,
            int totalSeats,
            BigDecimal basePrice) {
        public static ShowResponse from(Show s) {
            return new ShowResponse(s.getId(), s.getMovieId(), s.getScreen(), s.getStartsAt(),
                    s.getTotalSeats(), s.getBasePrice());
        }
    }
}
