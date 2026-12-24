package com.alengeorge.moviedb.catalog;

public record DemoMovie(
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
        String backdrop,
        Double imdbRating,
        Integer metascore,
        String rottenTomatoes,
        String trailerUrl,
        boolean trending,
        boolean popular
) {
}
