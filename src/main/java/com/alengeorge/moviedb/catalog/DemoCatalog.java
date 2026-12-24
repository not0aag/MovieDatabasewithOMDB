package com.alengeorge.moviedb.catalog;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Component
public class DemoCatalog {

    private final List<DemoMovie> movies;

    public DemoCatalog(ObjectMapper objectMapper) {
        try (InputStream in = new ClassPathResource("demo/movies.json").getInputStream()) {
            this.movies = List.copyOf(objectMapper.readValue(in, new TypeReference<>() {
            }));
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to load demo catalog", ex);
        }
    }

    public List<DemoMovie> all() {
        return movies;
    }

    public int size() {
        return movies.size();
    }

    public Optional<DemoMovie> findByImdbId(String imdbId) {
        if (imdbId == null) {
            return Optional.empty();
        }
        return movies.stream()
                .filter(movie -> movie.imdbId().equalsIgnoreCase(imdbId))
                .findFirst();
    }

    public List<DemoMovie> search(String query, String type, Integer year) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return movies.stream()
                .filter(movie -> needle.isBlank()
                        || movie.title().toLowerCase(Locale.ROOT).contains(needle)
                        || (movie.director() != null && movie.director().toLowerCase(Locale.ROOT).contains(needle))
                        || (movie.actors() != null && movie.actors().toLowerCase(Locale.ROOT).contains(needle))
                        || (movie.genre() != null && movie.genre().toLowerCase(Locale.ROOT).contains(needle)))
                .filter(movie -> type == null || type.isBlank() || type.equalsIgnoreCase(movie.type()))
                .filter(movie -> year == null || year.equals(movie.year()))
                .toList();
    }

    public List<DemoMovie> trending() {
        List<DemoMovie> flagged = movies.stream().filter(DemoMovie::trending).toList();
        return flagged.isEmpty() ? movies.stream().limit(12).toList() : flagged;
    }

    public List<DemoMovie> popular() {
        List<DemoMovie> flagged = movies.stream().filter(DemoMovie::popular).toList();
        return flagged.isEmpty() ? movies.stream().skip(8).limit(12).toList() : flagged;
    }
}
