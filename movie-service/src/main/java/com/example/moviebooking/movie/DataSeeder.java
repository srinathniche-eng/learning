package com.example.moviebooking.movie;

import com.example.moviebooking.movie.domain.Movie;
import com.example.moviebooking.movie.domain.Show;
import com.example.moviebooking.movie.repo.MovieRepository;
import com.example.moviebooking.movie.repo.ShowRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Seeds a couple of movies and shows on startup so the system is demoable
 * out of the box. Guarded so it only runs on an empty database.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final MovieRepository movies;
    private final ShowRepository shows;

    public DataSeeder(MovieRepository movies, ShowRepository shows) {
        this.movies = movies;
        this.shows = shows;
    }

    @Override
    public void run(String... args) {
        if (movies.count() > 0) {
            return;
        }
        Movie dune = movies.save(new Movie("Dune: Part Two", "Paul Atreides unites the Fremen.", 166));
        Movie oppenheimer = movies.save(new Movie("Oppenheimer", "The father of the atomic bomb.", 180));

        shows.save(new Show(dune.getId(), "Screen 1",
                Instant.now().plus(1, ChronoUnit.DAYS), 50, new BigDecimal("12.50")));
        shows.save(new Show(oppenheimer.getId(), "Screen 2",
                Instant.now().plus(2, ChronoUnit.DAYS), 40, new BigDecimal("11.00")));

        log.info("Seeded {} movies and {} shows", movies.count(), shows.count());
    }
}
