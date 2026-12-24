package com.alengeorge.moviedb.controller;

import com.alengeorge.moviedb.dto.AddLibraryRequest;
import com.alengeorge.moviedb.dto.LibraryItemResponse;
import com.alengeorge.moviedb.dto.PageResponse;
import com.alengeorge.moviedb.dto.UpdateLibraryRequest;
import com.alengeorge.moviedb.service.LibraryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/library")
public class LibraryController {

    private final LibraryService libraryService;

    public LibraryController(LibraryService libraryService) {
        this.libraryService = libraryService;
    }

    @GetMapping
    public PageResponse<LibraryItemResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) Integer yearFrom,
            @RequestParam(required = false) Integer yearTo,
            @RequestParam(required = false) Double minRating,
            @RequestParam(required = false) Boolean watched,
            @RequestParam(required = false) Boolean favorite,
            @RequestParam(required = false) Long collection,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String order,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return libraryService.search(q, genre, yearFrom, yearTo, minRating, watched, favorite, collection, sort, order, page, size);
    }

    @GetMapping("/recent")
    public List<LibraryItemResponse> recent() {
        return libraryService.recentlyAdded();
    }

    @GetMapping("/{id}")
    public LibraryItemResponse get(@PathVariable Long id) {
        return libraryService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LibraryItemResponse add(@Valid @RequestBody AddLibraryRequest request) {
        return libraryService.add(request);
    }

    @PutMapping("/{id}")
    public LibraryItemResponse update(@PathVariable Long id, @Valid @RequestBody UpdateLibraryRequest request) {
        return libraryService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        libraryService.delete(id);
    }
}
