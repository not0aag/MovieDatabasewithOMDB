package com.alengeorge.moviedb.dto;

import java.time.Instant;
import java.util.List;

public record LibraryItemResponse(
        Long id,
        String imdbId,
        String title,
        Integer year,
        String type,
        String rated,
        String runtime,
        String genre,
        String director,
        String actors,
        String plot,
        String poster,
        Double imdbRating,
        Integer metascore,
        String rottenTomatoes,
        String trailerUrl,
        Double personalRating,
        String notes,
        boolean watched,
        Instant watchedAt,
        boolean favorite,
        Instant addedAt,
        List<Long> collectionIds
) {
}
