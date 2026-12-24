package com.alengeorge.moviedb.service;

import com.alengeorge.moviedb.dto.LibraryItemResponse;
import com.alengeorge.moviedb.dto.TitleDetails;
import com.alengeorge.moviedb.entity.LibraryEntry;
import com.alengeorge.moviedb.entity.MovieCollection;
import com.alengeorge.moviedb.repository.MovieCollectionRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LibraryMapper {

    private final MovieCollectionRepository collectionRepository;

    public LibraryMapper(MovieCollectionRepository collectionRepository) {
        this.collectionRepository = collectionRepository;
    }

    public LibraryItemResponse toResponse(LibraryEntry entry) {
        List<Long> collectionIds = collectionRepository.findAllWithMovies().stream()
                .filter(collection -> collection.getMovies().stream().anyMatch(movie -> movie.getId().equals(entry.getId())))
                .map(MovieCollection::getId)
                .toList();
        return toResponse(entry, collectionIds);
    }

    public LibraryItemResponse toResponse(LibraryEntry entry, List<Long> collectionIds) {
        return new LibraryItemResponse(
                entry.getId(),
                entry.getImdbId(),
                entry.getTitle(),
                entry.getYear(),
                entry.getType(),
                entry.getRated(),
                entry.getRuntime(),
                entry.getGenre(),
                entry.getDirector(),
                entry.getActors(),
                entry.getPlot(),
                entry.getPoster(),
                entry.getImdbRating(),
                entry.getMetascore(),
                entry.getRottenTomatoes(),
                entry.getTrailerUrl(),
                entry.getPersonalRating(),
                entry.getNotes(),
                entry.isWatched(),
                entry.getWatchedAt(),
                entry.isFavorite(),
                entry.getAddedAt(),
                collectionIds
        );
    }

    public LibraryEntry fromDetails(TitleDetails details) {
        LibraryEntry entry = new LibraryEntry();
        entry.setImdbId(details.imdbId());
        entry.setTitle(details.title());
        entry.setYear(details.year());
        entry.setType(details.type());
        entry.setRated(details.rated());
        entry.setRuntime(details.runtime());
        entry.setGenre(details.genre());
        entry.setDirector(details.director());
        entry.setActors(details.actors());
        entry.setPlot(details.plot());
        entry.setPoster(details.poster());
        entry.setImdbRating(details.imdbRating());
        entry.setMetascore(details.metascore());
        entry.setRottenTomatoes(details.rottenTomatoes());
        entry.setTrailerUrl(details.trailerUrl());
        return entry;
    }
}
