package com.alengeorge.moviedb.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LibraryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void addUpdateFilterAndRejectDuplicates() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/library")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"imdbId\":\"tt1375666\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Inception"))
                .andReturn();
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/library")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"imdbId\":\"tt1375666\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(put("/api/library/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"personalRating\":4.5,\"notes\":\"Mind-bending\",\"watched\":true,\"favorite\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.personalRating").value(4.5))
                .andExpect(jsonPath("$.watched").value(true))
                .andExpect(jsonPath("$.favorite").value(true));

        mockMvc.perform(get("/api/library").param("favorite", "true").param("q", "ince"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/library").param("sort", "title").param("order", "asc").param("page", "0").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(5));

        mockMvc.perform(put("/api/library/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"personalRating\":4.2}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/library/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/library/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidImdbId() throws Exception {
        mockMvc.perform(post("/api/library")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"imdbId\":\"nope\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.imdbId").exists());
    }
}
