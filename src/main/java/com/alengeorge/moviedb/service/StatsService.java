package com.alengeorge.moviedb.service;

import com.alengeorge.moviedb.dto.LibraryItemResponse;
import com.alengeorge.moviedb.dto.StatsResponse;
import com.alengeorge.moviedb.entity.LibraryEntry;
import com.alengeorge.moviedb.repository.LibraryEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class StatsService {

    private final LibraryEntryRepository libraryEntryRepository;
    private final LibraryMapper mapper;

    public StatsService(LibraryEntryRepository libraryEntryRepository, LibraryMapper mapper) {
        this.libraryEntryRepository = libraryEntryRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public StatsResponse stats() {
        List<LibraryEntry> entries = libraryEntryRepository.findAll();
        long watched = entries.stream().filter(LibraryEntry::isWatched).count();
        long favorites = entries.stream().filter(LibraryEntry::isFavorite).count();
        Double avgImdb = average(entries.stream().map(LibraryEntry::getImdbRating).filter(v -> v != null).toList());
        Double avgPersonal = average(entries.stream().map(LibraryEntry::getPersonalRating).filter(v -> v != null).toList());
        Map<String, Long> genres = new TreeMap<>();
        Map<String, Long> decades = new TreeMap<>();
        for (LibraryEntry entry : entries) {
            if (entry.getGenre() != null) {
                for (String genre : entry.getGenre().split(",")) {
                    String key = genre.trim();
                    if (!key.isBlank()) {
                        genres.merge(key, 1L, Long::sum);
                    }
                }
            }
            if (entry.getYear() != null) {
                String decade = (entry.getYear() / 10) * 10 + "s";
                decades.merge(decade, 1L, Long::sum);
            }
        }
        List<LibraryItemResponse> recent = libraryEntryRepository.findTop12ByOrderByAddedAtDesc().stream()
                .map(mapper::toResponse)
                .toList();
        return new StatsResponse(
                entries.size(),
                watched,
                entries.size() - watched,
                favorites,
                avgImdb,
                avgPersonal,
                new LinkedHashMap<>(genres),
                new LinkedHashMap<>(decades),
                recent
        );
    }

    private static Double average(List<Double> values) {
        if (values.isEmpty()) {
            return null;
        }
        double sum = values.stream().mapToDouble(Double::doubleValue).sum();
        return Math.round((sum / values.size()) * 10.0) / 10.0;
    }
}
