package com.alengeorge.moviedb.controller;

import com.alengeorge.moviedb.dto.PageResponse;
import com.alengeorge.moviedb.dto.Suggestion;
import com.alengeorge.moviedb.dto.TitleSummary;
import com.alengeorge.moviedb.exception.BadRequestException;
import com.alengeorge.moviedb.service.CatalogService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Validated
@RequestMapping("/api/search")
public class SearchController {

    private final CatalogService catalogService;

    public SearchController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public PageResponse<TitleSummary> search(
            @RequestParam @Size(min = 1, max = 100) String q,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String year
    ) {
        if (q.isBlank()) {
            throw new BadRequestException("q must not be blank");
        }
        return catalogService.search(q.trim(), page, type, year);
    }

    @GetMapping("/suggest")
    public List<Suggestion> suggest(@RequestParam @Size(max = 100) String q) {
        return catalogService.suggest(q);
    }
}
