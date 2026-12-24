package com.alengeorge.moviedb.client;

import com.alengeorge.moviedb.config.ApiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Optional;

@Component
public class OmdbClient {

    private static final Logger log = LoggerFactory.getLogger(OmdbClient.class);

    private final RestClient restClient;
    private final ApiProperties properties;

    public OmdbClient(RestClient restClient, ApiProperties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    public Optional<JsonNode> search(String query, int page, String type, String year) {
        if (!properties.hasOmdbKey()) {
            return Optional.empty();
        }
        UriComponentsBuilder uri = UriComponentsBuilder.fromUriString(properties.getOmdbBaseUrl())
                .queryParam("apikey", properties.getOmdbApiKey())
                .queryParam("s", query)
                .queryParam("page", page);
        if (type != null && !type.isBlank()) {
            uri.queryParam("type", type);
        }
        if (year != null && !year.isBlank()) {
            uri.queryParam("y", year);
        }
        return get(uri.toUriString());
    }

    public Optional<JsonNode> findById(String imdbId) {
        if (!properties.hasOmdbKey()) {
            return Optional.empty();
        }
        String uri = UriComponentsBuilder.fromUriString(properties.getOmdbBaseUrl())
                .queryParam("apikey", properties.getOmdbApiKey())
                .queryParam("i", imdbId)
                .queryParam("plot", "full")
                .toUriString();
        return get(uri);
    }

    public Optional<JsonNode> findByTitle(String title, Integer year) {
        if (!properties.hasOmdbKey()) {
            return Optional.empty();
        }
        UriComponentsBuilder uri = UriComponentsBuilder.fromUriString(properties.getOmdbBaseUrl())
                .queryParam("apikey", properties.getOmdbApiKey())
                .queryParam("t", title)
                .queryParam("plot", "full");
        if (year != null) {
            uri.queryParam("y", year);
        }
        return get(uri.toUriString());
    }

    private Optional<JsonNode> get(String uri) {
        try {
            JsonNode body = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(JsonNode.class);
            if (body == null || "False".equalsIgnoreCase(text(body, "Response"))) {
                return Optional.empty();
            }
            return Optional.of(body);
        } catch (RestClientException ex) {
            log.warn("OMDb request failed: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }
}
