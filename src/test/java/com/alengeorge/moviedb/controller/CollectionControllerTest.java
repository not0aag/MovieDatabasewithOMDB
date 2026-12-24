package com.alengeorge.moviedb.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CollectionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void seededCollectionsAndCustomCollectionLifecycle() throws Exception {
        mockMvc.perform(get("/api/collections"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(3)));

        MvcResult createdMovie = mockMvc.perform(post("/api/library")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"imdbId\":\"tt0111161\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long movieId = objectMapper.readTree(createdMovie.getResponse().getContentAsString()).get("id").asLong();

        MvcResult created = mockMvc.perform(post("/api/collections")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Weekend picks\",\"description\":\"Comfort watches\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Weekend picks"))
                .andReturn();
        long collectionId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/collections/" + collectionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Sunday picks\",\"description\":\"Updated\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sunday picks"));

        mockMvc.perform(post("/api/collections/" + collectionId + "/movies/" + movieId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movieCount").value(1));

        mockMvc.perform(get("/api/library").param("collection", String.valueOf(collectionId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(delete("/api/collections/" + collectionId + "/movies/" + movieId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movieCount").value(0));

        mockMvc.perform(delete("/api/collections/" + collectionId))
                .andExpect(status().isNoContent());
    }

    @Test
    void cannotDeleteBuiltInCollection() throws Exception {
        MvcResult list = mockMvc.perform(get("/api/collections")).andReturn();
        JsonNode collections = objectMapper.readTree(list.getResponse().getContentAsString());
        long watchlistId = 0;
        for (JsonNode collection : collections) {
            if ("Watchlist".equals(collection.get("name").asText())) {
                watchlistId = collection.get("id").asLong();
            }
        }
        mockMvc.perform(delete("/api/collections/" + watchlistId))
                .andExpect(status().isBadRequest());
    }
}
