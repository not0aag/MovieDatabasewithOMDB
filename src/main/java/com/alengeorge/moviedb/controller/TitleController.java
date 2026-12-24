package com.alengeorge.moviedb.controller;

import com.alengeorge.moviedb.dto.TitleDetails;
import com.alengeorge.moviedb.service.CatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/titles")
public class TitleController {

    private final CatalogService catalogService;

    public TitleController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/{id}")
    public TitleDetails details(@PathVariable String id) {
        return catalogService.details(id);
    }
}
