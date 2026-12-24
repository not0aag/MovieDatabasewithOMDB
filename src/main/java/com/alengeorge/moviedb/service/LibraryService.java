package com.alengeorge.moviedb.service;

import com.alengeorge.moviedb.dto.AddLibraryRequest;
import com.alengeorge.moviedb.dto.LibraryItemResponse;
import com.alengeorge.moviedb.dto.PageResponse;
import com.alengeorge.moviedb.dto.TitleDetails;
import com.alengeorge.moviedb.dto.UpdateLibraryRequest;
import com.alengeorge.moviedb.entity.LibraryEntry;
import com.alengeorge.moviedb.entity.MovieCollection;
import com.alengeorge.moviedb.exception.BadRequestException;
import com.alengeorge.moviedb.exception.ConflictException;
import com.alengeorge.moviedb.exception.NotFoundException;
import com.alengeorge.moviedb.repository.LibraryEntryRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class LibraryService {

    private static final Set<String> SORTS = Set.of("title", "year", "rating", "personalRating", "addedAt");

    private final LibraryEntryRepository libraryEntryRepository;
    private final CatalogService catalogService;
    private final CollectionService collectionService;
    private final LibraryMapper mapper;

    public LibraryService(
            LibraryEntryRepository libraryEntryRepository,
            CatalogService catalogService,
            CollectionService collectionService,
            LibraryMapper mapper
    ) {
        this.libraryEntryRepository = libraryEntryRepository;
        this.catalogService = catalogService;
        this.collectionService = collectionService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<LibraryItemResponse> search(
            String q,
            String genre,
            Integer yearFrom,
            Integer yearTo,
            Double minRating,
            Boolean watched,
            Boolean favorite,
            Long collection,
            String sort,
            String order,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        String sortField = sort == null || sort.isBlank() ? "addedAt" : sort;
        if (!SORTS.contains(sortField)) {
            throw new BadRequestException("Unsupported sort field: " + sortField);
        }
        String property = switch (sortField) {
            case "rating" -> "imdbRating";
            case "year" -> "year";
            case "personalRating" -> "personalRating";
            case "title" -> "title";
            default -> "addedAt";
        };
        Sort.Direction direction = "asc".equalsIgnoreCase(order) ? Sort.Direction.ASC : Sort.Direction.DESC;
        if ("title".equals(sortField) && (order == null || order.isBlank())) {
            direction = Sort.Direction.ASC;
        }
        Specification<LibraryEntry> spec = specification(q, genre, yearFrom, yearTo, minRating, watched, favorite, collection);
        Page<LibraryEntry> result = libraryEntryRepository.findAll(spec, PageRequest.of(safePage, safeSize, Sort.by(direction, property)));
        List<LibraryItemResponse> content = result.getContent().stream().map(mapper::toResponse).toList();
        return new PageResponse<>(content, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public LibraryItemResponse get(Long id) {
        return mapper.toResponse(require(id));
    }

    @Transactional(readOnly = true)
    public List<LibraryItemResponse> recentlyAdded() {
        return libraryEntryRepository.findTop12ByOrderByAddedAtDesc().stream().map(mapper::toResponse).toList();
    }

    @Transactional
    public LibraryItemResponse add(AddLibraryRequest request) {
        TitleDetails details = catalogService.resolveDetails(request.imdbId())
                .orElseThrow(() -> new NotFoundException("Title not found: " + request.imdbId()));
        if (libraryEntryRepository.existsByImdbIdIgnoreCase(details.imdbId())) {
            throw new ConflictException("'" + details.title() + "' is already in your library");
        }
        LibraryEntry saved = libraryEntryRepository.save(mapper.fromDetails(details));
        collectionService.syncMembership(saved);
        return mapper.toResponse(saved);
    }

    @Transactional
    public LibraryItemResponse update(Long id, UpdateLibraryRequest request) {
        LibraryEntry entry = require(id);
        if (Boolean.TRUE.equals(request.clearPersonalRating())) {
            entry.setPersonalRating(null);
        } else if (request.personalRating() != null) {
            double rating = request.personalRating();
            if (Math.abs(rating * 2 - Math.round(rating * 2)) > 0.001) {
                throw new BadRequestException("personalRating must be in 0.5 increments");
            }
            entry.setPersonalRating(rating);
        }
        if (request.notes() != null) {
            entry.setNotes(request.notes().isBlank() ? null : request.notes().trim());
        }
        if (request.watched() != null) {
            entry.setWatched(request.watched());
            entry.setWatchedAt(request.watched() ? Instant.now() : null);
        }
        if (request.favorite() != null) {
            entry.setFavorite(request.favorite());
        }
        collectionService.syncMembership(entry);
        return mapper.toResponse(entry);
    }

    @Transactional
    public void delete(Long id) {
        LibraryEntry entry = require(id);
        collectionService.removeFromAll(entry);
        libraryEntryRepository.delete(entry);
    }

    private LibraryEntry require(Long id) {
        return libraryEntryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Library movie not found: " + id));
    }

    private Specification<LibraryEntry> specification(
            String q,
            String genre,
            Integer yearFrom,
            Integer yearTo,
            Double minRating,
            Boolean watched,
            Boolean favorite,
            Long collection
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(cb.coalesce(root.get("director"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.get("actors"), "")), like)
                ));
            }
            if (genre != null && !genre.isBlank()) {
                predicates.add(cb.like(cb.lower(cb.coalesce(root.get("genre"), "")), "%" + genre.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (yearFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("year"), yearFrom));
            }
            if (yearTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("year"), yearTo));
            }
            if (minRating != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("imdbRating"), minRating));
            }
            if (watched != null) {
                predicates.add(cb.equal(root.get("watched"), watched));
            }
            if (favorite != null) {
                predicates.add(cb.equal(root.get("favorite"), favorite));
            }
            if (collection != null) {
                var subquery = query.subquery(Long.class);
                var collectionRoot = subquery.from(MovieCollection.class);
                var movies = collectionRoot.join("movies");
                subquery.select(movies.get("id")).where(cb.equal(collectionRoot.get("id"), collection));
                predicates.add(root.get("id").in(subquery));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
