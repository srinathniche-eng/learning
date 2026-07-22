package com.example.moviebooking.movie.api;

import com.example.moviebooking.movie.api.dto.ShowDtos.CreateShowRequest;
import com.example.moviebooking.movie.api.dto.ShowDtos.ShowResponse;
import com.example.moviebooking.movie.domain.Show;
import com.example.moviebooking.movie.service.MovieService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ShowController {

    private final MovieService service;

    public ShowController(MovieService service) {
        this.service = service;
    }

    @GetMapping("/api/shows/{id}")
    public ShowResponse get(@PathVariable Long id) {
        return ShowResponse.from(service.getShow(id));
    }

    @GetMapping("/api/shows")
    public List<ShowResponse> listForMovie(@RequestParam Long movieId) {
        return service.listShowsForMovie(movieId).stream().map(ShowResponse::from).toList();
    }

    @PostMapping("/api/shows")
    @ResponseStatus(HttpStatus.CREATED)
    public ShowResponse create(@Valid @RequestBody CreateShowRequest request) {
        Show saved = service.createShow(new Show(request.movieId(), request.screen(),
                request.startsAt(), request.totalSeats(), request.basePrice()));
        return ShowResponse.from(saved);
    }
}
