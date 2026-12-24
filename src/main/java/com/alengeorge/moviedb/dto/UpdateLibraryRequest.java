package com.alengeorge.moviedb.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

public record UpdateLibraryRequest(
        @DecimalMin(value = "0.5", message = "personalRating must be at least 0.5")
        @DecimalMax(value = "5.0", message = "personalRating must be at most 5.0")
        Double personalRating,
        Boolean clearPersonalRating,
        @Size(max = 2000, message = "notes must be 2000 characters or fewer")
        String notes,
        Boolean watched,
        Boolean favorite
) {
}
