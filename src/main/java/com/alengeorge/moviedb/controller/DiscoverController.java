package com.alengeorge.moviedb.controller;

import com.alengeorge.moviedb.dto.TitleSummary;
import com.alengeorge.moviedb.service.CatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/discover")
public class DiscoverController {

    private final CatalogService catalogService;

    public DiscoverController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/trending")
    public List<TitleSummary> trending() {
        return catalogService.trending();
    }

    @GetMapping("/popular")
    public List<TitleSummary> popular() {
        return catalogService.popular();
    }
}
