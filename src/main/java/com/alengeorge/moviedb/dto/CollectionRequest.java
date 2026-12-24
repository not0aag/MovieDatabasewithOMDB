package com.alengeorge.moviedb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CollectionRequest(
        @NotBlank @Size(max = 80) String name,
        @Size(max = 500) String description
) {
}
