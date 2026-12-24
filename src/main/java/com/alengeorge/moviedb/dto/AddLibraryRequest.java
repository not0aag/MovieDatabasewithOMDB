package com.alengeorge.moviedb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AddLibraryRequest(
        @NotBlank
        @Pattern(regexp = "^(tt\\d{5,}|tmdb-\\d+)$", message = "imdbId must look like tt0111161 or tmdb-550")
        String imdbId
) {
}
