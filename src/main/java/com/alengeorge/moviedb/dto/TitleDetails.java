package com.alengeorge.moviedb.dto;

public record TitleDetails(
        String imdbId,
        String tmdbId,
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
        String backdrop,
        Double imdbRating,
        Integer metascore,
        String rottenTomatoes,
        String trailerUrl,
        boolean inLibrary,
        Long libraryId
) {
}
