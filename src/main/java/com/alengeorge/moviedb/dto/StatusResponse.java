package com.alengeorge.moviedb.dto;

public record StatusResponse(String mode, boolean omdb, boolean tmdb, int demoCatalogSize) {
}
