package com.alengeorge.moviedb.controller;

import com.alengeorge.moviedb.dto.StatusResponse;
import com.alengeorge.moviedb.service.CatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/status")
public class StatusController {

    private final CatalogService catalogService;

    public StatusController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public StatusResponse status() {
        return catalogService.status();
    }
}
