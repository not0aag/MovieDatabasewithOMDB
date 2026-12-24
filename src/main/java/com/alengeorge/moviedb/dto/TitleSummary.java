package com.alengeorge.moviedb.dto;

public record TitleSummary(
        String imdbId,
        String tmdbId,
        String title,
        Integer year,
        String type,
        String poster,
        Double imdbRating,
        String genre
) {
}
