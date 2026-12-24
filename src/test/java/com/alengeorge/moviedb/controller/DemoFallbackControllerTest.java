package com.alengeorge.moviedb.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DemoFallbackControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void statusReportsDemoModeWhenKeysAreMissing() throws Exception {
        mockMvc.perform(get("/api/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("demo"))
                .andExpect(jsonPath("$.omdb").value(false))
                .andExpect(jsonPath("$.tmdb").value(false))
                .andExpect(jsonPath("$.demoCatalogSize").value(greaterThan(40)));
    }

    @Test
    void searchUsesDemoCatalog() throws Exception {
        mockMvc.perform(get("/api/search").param("q", "inception"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.content[0].imdbId").value("tt1375666"))
                .andExpect(jsonPath("$.content[0].title").value("Inception"));
    }

    @Test
    void suggestionsUseDemoCatalog() throws Exception {
        mockMvc.perform(get("/api/search/suggest").param("q", "dark"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$[0].title").value("The Dark Knight"));
    }

    @Test
    void detailsUseDemoCatalog() throws Exception {
        mockMvc.perform(get("/api/titles/tt0111161"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("The Shawshank Redemption"))
                .andExpect(jsonPath("$.director").value("Frank Darabont"));
    }

    @Test
    void trendingAndPopularUseDemoCatalog() throws Exception {
        mockMvc.perform(get("/api/discover/trending"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))));
        mockMvc.perform(get("/api/discover/popular"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))));
    }

    @Test
    void searchRequiresQuery() throws Exception {
        mockMvc.perform(get("/api/search").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownTitleReturns404() throws Exception {
        mockMvc.perform(get("/api/titles/tt0000001"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
