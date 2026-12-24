package com.alengeorge.moviedb.service;

import com.alengeorge.moviedb.dto.CollectionRequest;
import com.alengeorge.moviedb.dto.CollectionResponse;
import com.alengeorge.moviedb.dto.LibraryItemResponse;
import com.alengeorge.moviedb.entity.LibraryEntry;
import com.alengeorge.moviedb.entity.MovieCollection;
import com.alengeorge.moviedb.exception.BadRequestException;
import com.alengeorge.moviedb.exception.ConflictException;
import com.alengeorge.moviedb.exception.NotFoundException;
import com.alengeorge.moviedb.repository.LibraryEntryRepository;
import com.alengeorge.moviedb.repository.MovieCollectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CollectionService {

    public static final String WATCHLIST = "Watchlist";
    public static final String FAVORITES = "Favorites";
    public static final String WATCHED = "Watched";

    private final MovieCollectionRepository collectionRepository;
    private final LibraryEntryRepository libraryEntryRepository;
    private final LibraryMapper mapper;

    public CollectionService(
            MovieCollectionRepository collectionRepository,
            LibraryEntryRepository libraryEntryRepository,
            LibraryMapper mapper
    ) {
        this.collectionRepository = collectionRepository;
        this.libraryEntryRepository = libraryEntryRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<CollectionResponse> list(boolean includeMovies) {
        return collectionRepository.findAllWithMovies().stream()
                .sorted((a, b) -> {
                    if (a.isSystemCollection() != b.isSystemCollection()) {
                        return a.isSystemCollection() ? -1 : 1;
                    }
                    return a.getName().compareToIgnoreCase(b.getName());
                })
                .map(collection -> toResponse(collection, includeMovies))
                .toList();
    }

    @Transactional(readOnly = true)
    public CollectionResponse get(Long id) {
        return toResponse(require(id), true);
    }

    @Transactional
    public CollectionResponse create(CollectionRequest request) {
        if (collectionRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new ConflictException("A collection named '" + request.name().trim() + "' already exists");
        }
        MovieCollection collection = new MovieCollection();
        collection.setName(request.name().trim());
        collection.setDescription(blankToNull(request.description()));
        collection.setSystemCollection(false);
        return toResponse(collectionRepository.save(collection), true);
    }

    @Transactional
    public CollectionResponse update(Long id, CollectionRequest request) {
        MovieCollection collection = require(id);
        String name = request.name().trim();
        collectionRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ConflictException("A collection named '" + name + "' already exists");
                });
        if (collection.isSystemCollection() && !collection.getName().equalsIgnoreCase(name)) {
            throw new BadRequestException("Built-in collections cannot be renamed");
        }
        collection.setName(name);
        collection.setDescription(blankToNull(request.description()));
        return toResponse(collection, true);
    }

    @Transactional
    public void delete(Long id) {
        MovieCollection collection = require(id);
        if (collection.isSystemCollection()) {
            throw new BadRequestException("Built-in collections cannot be deleted");
        }
        collection.getMovies().clear();
        collectionRepository.delete(collection);
    }

    @Transactional
    public CollectionResponse addMovie(Long collectionId, Long movieId) {
        MovieCollection collection = require(collectionId);
        LibraryEntry movie = libraryEntryRepository.findById(movieId)
                .orElseThrow(() -> new NotFoundException("Library movie not found: " + movieId));
        collection.getMovies().add(movie);
        syncFlagsFromCollection(collection, movie, true);
        return toResponse(collection, true);
    }

    @Transactional
    public CollectionResponse removeMovie(Long collectionId, Long movieId) {
        MovieCollection collection = require(collectionId);
        LibraryEntry movie = libraryEntryRepository.findById(movieId)
                .orElseThrow(() -> new NotFoundException("Library movie not found: " + movieId));
        collection.getMovies().removeIf(entry -> entry.getId().equals(movieId));
        syncFlagsFromCollection(collection, movie, false);
        return toResponse(collection, true);
    }

    @Transactional
    public void syncMembership(LibraryEntry movie) {
        setMembership(WATCHLIST, movie, !movie.isWatched());
        setMembership(FAVORITES, movie, movie.isFavorite());
        setMembership(WATCHED, movie, movie.isWatched());
    }

    @Transactional
    public void removeFromAll(LibraryEntry movie) {
        for (MovieCollection collection : collectionRepository.findAllWithMovies()) {
            collection.getMovies().removeIf(entry -> entry.getId().equals(movie.getId()));
        }
    }

    public MovieCollection requireByName(String name) {
        return collectionRepository.findByNameIgnoreCase(name)
                .orElseThrow(() -> new NotFoundException("Collection not found: " + name));
    }

    private void setMembership(String name, LibraryEntry movie, boolean shouldContain) {
        collectionRepository.findByNameIgnoreCase(name).ifPresent(collection -> {
            MovieCollection loaded = require(collection.getId());
            if (shouldContain) {
                loaded.getMovies().add(movie);
            } else {
                loaded.getMovies().removeIf(entry -> entry.getId().equals(movie.getId()));
            }
        });
    }

    private void syncFlagsFromCollection(MovieCollection collection, LibraryEntry movie, boolean added) {
        if (FAVORITES.equalsIgnoreCase(collection.getName())) {
            movie.setFavorite(added);
        }
        if (WATCHED.equalsIgnoreCase(collection.getName())) {
            movie.setWatched(added);
            movie.setWatchedAt(added ? java.time.Instant.now() : null);
        }
        if (WATCHLIST.equalsIgnoreCase(collection.getName()) && added) {
            movie.setWatched(false);
            movie.setWatchedAt(null);
        }
    }

    private MovieCollection require(Long id) {
        return collectionRepository.findWithMovies(id)
                .orElseThrow(() -> new NotFoundException("Collection not found: " + id));
    }

    private CollectionResponse toResponse(MovieCollection collection, boolean includeMovies) {
        List<LibraryEntry> movies = collection.getMovies().stream().toList();
        List<String> posters = movies.stream()
                .map(LibraryEntry::getPoster)
                .filter(poster -> poster != null && !poster.isBlank())
                .limit(4)
                .toList();
        List<LibraryItemResponse> items = includeMovies
                ? movies.stream().map(movie -> mapper.toResponse(movie, List.of(collection.getId()))).toList()
                : List.of();
        return new CollectionResponse(
                collection.getId(),
                collection.getName(),
                collection.getDescription(),
                collection.isSystemCollection(),
                collection.getCreatedAt(),
                movies.size(),
                posters,
                items
        );
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
