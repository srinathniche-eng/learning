package com.example.moviebooking.movie.api;

import com.example.moviebooking.movie.api.dto.MovieDtos.CreateMovieRequest;
import com.example.moviebooking.movie.api.dto.MovieDtos.MovieResponse;
import com.example.moviebooking.movie.service.MovieService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private final MovieService service;

    public MovieController(MovieService service) {
        this.service = service;
    }

    @GetMapping
    public List<MovieResponse> list() {
        return service.listMovies().stream().map(MovieResponse::from).toList();
    }

    @GetMapping("/{id}")
    public MovieResponse get(@PathVariable Long id) {
        return MovieResponse.from(service.getMovie(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MovieResponse create(@Valid @RequestBody CreateMovieRequest request) {
        return MovieResponse.from(
                service.createMovie(request.title(), request.description(), request.durationMinutes()));
    }
}
