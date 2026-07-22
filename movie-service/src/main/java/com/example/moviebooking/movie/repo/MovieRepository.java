package com.example.moviebooking.movie.repo;

import com.example.moviebooking.movie.domain.Movie;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovieRepository extends JpaRepository<Movie, Long> {
}
