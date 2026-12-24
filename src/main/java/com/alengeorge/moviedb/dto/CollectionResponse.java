package com.alengeorge.moviedb.dto;

import java.time.Instant;
import java.util.List;

public record CollectionResponse(
        Long id,
        String name,
        String description,
        boolean systemCollection,
        Instant createdAt,
        int movieCount,
        List<String> posters,
        List<LibraryItemResponse> movies
) {
}
