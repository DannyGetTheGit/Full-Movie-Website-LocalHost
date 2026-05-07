package com.movierecommender.movierecommender.service;

import com.movierecommender.movierecommender.ds.MovieCache;
import com.movierecommender.movierecommender.dto.MovieDto;
import com.movierecommender.movierecommender.model.Movie;
import com.movierecommender.movierecommender.repository.MovieRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MovieService {

    private final MovieRepository movieRepository;
    // HashMap (MovieCache): O(1) lookup by tmdbId, avoids repeat DB hits for hot reads
    private final MovieCache movieCache;

    public List<MovieDto> searchMovies(String query) {
        return movieRepository.findByTitleContainingIgnoreCase(query).stream()
                .map(MovieService::toDto)
                .collect(Collectors.toList());
    }

    // Returns all movies sorted by id ASC so the seeded "featured" movie (Precious, id=1) appears first.
    public List<MovieDto> getPopularMovies() {
        return movieRepository.findAll(Sort.by("id").ascending()).stream()
                .map(MovieService::toDto)
                .collect(Collectors.toList());
    }

    public MovieDto getMovieDetails(Long tmdbId) {
        MovieDto cached = movieCache.get(tmdbId);
        if (cached != null) return cached;

        return movieRepository.findByTmdbId(tmdbId)
                .map(MovieService::toDto)
                .map(dto -> { movieCache.put(tmdbId, dto); return dto; })
                .orElse(null);
    }

    static MovieDto toDto(Movie m) {
        return MovieDto.builder()
                .id(m.getId())
                .tmdbId(m.getTmdbId())
                .title(m.getTitle())
                .genre(m.getGenre())
                .rating(m.getRating())
                .length(m.getLength())
                .year(m.getYear())
                .age(m.getAge())
                .poster(m.getPoster())
                .overview(m.getOverview())
                .releaseDate(m.getReleaseDate())
                .build();
    }
}
