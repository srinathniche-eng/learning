package com.example.moviebooking.movie.service;

import com.example.moviebooking.common.exception.ResourceNotFoundException;
import com.example.moviebooking.movie.domain.Movie;
import com.example.moviebooking.movie.domain.Show;
import com.example.moviebooking.movie.repo.MovieRepository;
import com.example.moviebooking.movie.repo.ShowRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MovieService {

    private final MovieRepository movies;
    private final ShowRepository shows;

    public MovieService(MovieRepository movies, ShowRepository shows) {
        this.movies = movies;
        this.shows = shows;
    }

    @Transactional
    public Movie createMovie(String title, String description, int durationMinutes) {
        return movies.save(new Movie(title, description, durationMinutes));
    }

    @Transactional(readOnly = true)
    public List<Movie> listMovies() {
        return movies.findAll();
    }

    @Transactional(readOnly = true)
    public Movie getMovie(Long id) {
        return movies.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie", id));
    }

    @Transactional
    public Show createShow(Show show) {
        // A show cannot reference a movie that does not exist; validate up-front
        // rather than deferring to a database constraint violation later.
        getMovie(show.getMovieId());
        return shows.save(show);
    }

    @Transactional(readOnly = true)
    public Show getShow(Long id) {
        return shows.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Show", id));
    }

    @Transactional(readOnly = true)
    public List<Show> listShowsForMovie(Long movieId) {
        getMovie(movieId);
        return shows.findByMovieId(movieId);
    }
}
