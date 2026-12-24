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
public class TmdbClient {

    private static final Logger log = LoggerFactory.getLogger(TmdbClient.class);

    private final RestClient restClient;
    private final ApiProperties properties;

    public TmdbClient(RestClient restClient, ApiProperties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    public Optional<JsonNode> searchMulti(String query, int page) {
        return get("/search/multi", uri -> uri
                .queryParam("query", query)
                .queryParam("page", page)
                .queryParam("include_adult", false));
    }

    public Optional<JsonNode> trending() {
        return get("/trending/movie/week", uri -> uri);
    }

    public Optional<JsonNode> popular() {
        return get("/movie/popular", uri -> uri.queryParam("page", 1));
    }

    public Optional<JsonNode> movieDetails(String tmdbId) {
        return get("/movie/" + tmdbId, uri -> uri.queryParam("append_to_response", "external_ids,videos,credits"));
    }

    public Optional<JsonNode> findByImdbId(String imdbId) {
        return get("/find/" + imdbId, uri -> uri.queryParam("external_source", "imdb_id"));
    }

    public String posterUrl(String path, String size) {
        if (path == null || path.isBlank() || "null".equals(path)) {
            return null;
        }
        return properties.getTmdbImageBaseUrl() + "/" + size + path;
    }

    private Optional<JsonNode> get(String path, java.util.function.UnaryOperator<UriComponentsBuilder> customizer) {
        if (!properties.hasTmdbKey()) {
            return Optional.empty();
        }
        try {
            UriComponentsBuilder builder = UriComponentsBuilder
                    .fromUriString(properties.getTmdbBaseUrl() + path)
                    .queryParam("api_key", properties.getTmdbApiKey());
            JsonNode body = restClient.get()
                    .uri(customizer.apply(builder).toUriString())
                    .retrieve()
                    .body(JsonNode.class);
            return Optional.ofNullable(body);
        } catch (RestClientException ex) {
            log.warn("TMDb request failed: {}", ex.getMessage());
            return Optional.empty();
        }
    }
}
