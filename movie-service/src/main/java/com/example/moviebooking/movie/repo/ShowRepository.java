package com.example.moviebooking.movie.repo;

import com.example.moviebooking.movie.domain.Show;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShowRepository extends JpaRepository<Show, Long> {

    List<Show> findByMovieId(Long movieId);
}
