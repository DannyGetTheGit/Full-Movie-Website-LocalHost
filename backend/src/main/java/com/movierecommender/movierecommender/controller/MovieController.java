package com.movierecommender.movierecommender.controller;

import com.movierecommender.movierecommender.dto.MovieDto;
import com.movierecommender.movierecommender.service.MovieService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/movies")
@RequiredArgsConstructor
public class MovieController {

    private final MovieService movieService;

    // GET /api/movies             → returns all movies (Precious first by seeded id=1)
    // GET /api/movies?query=dune  → substring search on title
    @GetMapping
    ResponseEntity<List<MovieDto>> getMovies(@RequestParam(required = false) String query) {
        List<MovieDto> movies = (query != null && !query.isBlank())
                ? movieService.searchMovies(query)
                : movieService.getPopularMovies();
        return ResponseEntity.ok(movies);
    }

    // GET /api/movies/{tmdbId} → details for one movie from the local DB.
    @GetMapping("/{tmdbId}")
    ResponseEntity<MovieDto> getMovieDetails(@PathVariable Long tmdbId) {
        MovieDto movie = movieService.getMovieDetails(tmdbId);
        return movie != null ? ResponseEntity.ok(movie) : ResponseEntity.notFound().build();
    }
}
