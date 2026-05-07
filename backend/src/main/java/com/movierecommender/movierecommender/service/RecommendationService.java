package com.movierecommender.movierecommender.service;

import com.movierecommender.movierecommender.ds.MovieGraph;
import com.movierecommender.movierecommender.ds.MovieGraph.RatingEdge;
import com.movierecommender.movierecommender.dto.MovieDto;
import com.movierecommender.movierecommender.model.Movie;
import com.movierecommender.movierecommender.repository.MovieRepository;
import com.movierecommender.movierecommender.repository.RatingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecommendationService {

    private static final int HIGH_SCORE_THRESHOLD = 7;
    private static final int TOP_N = 10;

    private final MovieGraph movieGraph;
    private final RatingRepository ratingRepository;
    private final MovieRepository movieRepository;

    // Populate the graph from persisted ratings AFTER the app is fully ready,
    // so the DataSeeder CommandLineRunner has finished inserting rows first.
    // (Previously @PostConstruct, which fired before any CommandLineRunner — race condition.)
    @EventListener(ApplicationReadyEvent.class)
    void initGraph() {
        ratingRepository.findAll().forEach(r ->
                movieGraph.addRating(r.getUser().getId(), r.getMovie().getTmdbId(), r.getScore()));
    }

    public List<MovieDto> getRecommendations(Long userId) {
        // HashSet: O(1) membership check — track movies already rated to skip them later
        Set<Long> userHighRated = new HashSet<>();
        Set<Long> userAllRated = new HashSet<>();
        for (RatingEdge edge : movieGraph.getMoviesRatedByUser(userId)) {
            userAllRated.add(edge.targetId());
            if (edge.score() >= HIGH_SCORE_THRESHOLD) userHighRated.add(edge.targetId());
        }

        // Fall back to popular when the user has no ratings yet
        if (userHighRated.isEmpty()) {
            return popularFallback(userAllRated, Collections.emptySet());
        }

        // Step 2: traverse the graph to score candidate movies via collaborative filtering.
        // Weight = (similarUser's rating on shared movie / 10) × (candidate rating / 10)
        // so both agreement strength and candidate quality matter.
        // HashMap: aggregate scores per candidate movie
        Map<Long, Double> candidateScores = new HashMap<>();

        for (Long sharedMovieId : userHighRated) {
            for (RatingEdge similarUser : movieGraph.getUsersWhoRatedMovie(sharedMovieId)) {
                if (similarUser.targetId().equals(userId)) continue;

                for (RatingEdge candidate : movieGraph.getMoviesRatedByUser(similarUser.targetId())) {
                    if (candidate.score() < HIGH_SCORE_THRESHOLD) continue;
                    if (userAllRated.contains(candidate.targetId())) continue;

                    double weight = (similarUser.score() / 10.0) * (candidate.score() / 10.0);
                    candidateScores.merge(candidate.targetId(), weight, Double::sum);
                }
            }
        }

        // PriorityQueue (min-heap): O(n log k) top-K extraction.
        // When the heap exceeds size N, poll the smallest — leaving us with the top-N largest.
        PriorityQueue<Map.Entry<Long, Double>> minHeap = new PriorityQueue<>(
                Comparator.comparingDouble(Map.Entry::getValue));

        for (Map.Entry<Long, Double> entry : candidateScores.entrySet()) {
            minHeap.offer(entry);
            if (minHeap.size() > TOP_N) minHeap.poll();
        }

        // Sort descending and fetch movie details from the local DB
        List<Map.Entry<Long, Double>> sorted = new ArrayList<>(minHeap);
        sorted.sort(Comparator.comparingDouble(Map.Entry<Long, Double>::getValue).reversed());

        List<MovieDto> recommendations = new ArrayList<>();
        for (Map.Entry<Long, Double> entry : sorted) {
            movieRepository.findByTmdbId(entry.getKey())
                    .map(RecommendationService::toDto)
                    .ifPresent(recommendations::add);
        }

        // Pad with popular movies when collaborative filtering yields too few results
        if (recommendations.size() < TOP_N) {
            Set<Long> alreadyIncluded = recommendations.stream()
                    .map(MovieDto::getTmdbId).collect(Collectors.toSet());
            recommendations.addAll(popularFallback(userAllRated, alreadyIncluded));
            if (recommendations.size() > TOP_N) {
                return recommendations.subList(0, TOP_N);
            }
        }

        return recommendations;
    }

    private List<MovieDto> popularFallback(Set<Long> excludeTmdbIds, Set<Long> alreadyIncluded) {
        return movieRepository.findAll(Sort.by("rating").descending()).stream()
                .filter(m -> !excludeTmdbIds.contains(m.getTmdbId()))
                .filter(m -> !alreadyIncluded.contains(m.getTmdbId()))
                .limit(TOP_N)
                .map(RecommendationService::toDto)
                .collect(Collectors.toList());
    }

    private static MovieDto toDto(Movie m) {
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
