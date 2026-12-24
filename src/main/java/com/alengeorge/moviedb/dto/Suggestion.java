package com.alengeorge.moviedb.dto;

public record Suggestion(String imdbId, String tmdbId, String title, Integer year, String type, String poster) {
}
