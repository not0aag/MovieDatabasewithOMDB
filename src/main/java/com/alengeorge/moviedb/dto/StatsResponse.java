package com.alengeorge.moviedb.dto;

import java.util.List;
import java.util.Map;

public record StatsResponse(
        long total,
        long watched,
        long unwatched,
        long favorites,
        Double averageImdbRating,
        Double averagePersonalRating,
        Map<String, Long> genres,
        Map<String, Long> decades,
        List<LibraryItemResponse> recentlyAdded
) {
}
