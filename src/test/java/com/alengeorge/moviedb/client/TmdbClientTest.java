package com.alengeorge.moviedb.client;

import com.alengeorge.moviedb.config.ApiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TmdbClientTest {

    private MockRestServiceServer server;
    private TmdbClient client;
    private ApiProperties properties;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        properties = new ApiProperties();
        properties.setTmdbApiKey("test-key");
        properties.setTmdbBaseUrl("https://api.themoviedb.org/3");
        properties.setTmdbImageBaseUrl("https://image.tmdb.org/t/p");
        client = new TmdbClient(builder.build(), properties);
    }

    @Test
    void searchReturnsResults() {
        server.expect(requestTo(containsString("/search/multi")))
                .andRespond(withSuccess("{\"results\":[{\"id\":27205,\"title\":\"Inception\",\"media_type\":\"movie\"}]}", MediaType.APPLICATION_JSON));

        Optional<JsonNode> result = client.searchMulti("Inception", 1);

        assertThat(result).isPresent();
        assertThat(result.get().path("results").get(0).path("title").asText()).isEqualTo("Inception");
        server.verify();
    }

    @Test
    void trendingReturnsEmptyOnError() {
        server.expect(requestTo(containsString("/trending/movie/week")))
                .andRespond(withServerError());

        assertThat(client.trending()).isEmpty();
        server.verify();
    }

    @Test
    void posterUrlBuildsCdnPath() {
        assertThat(client.posterUrl("/abc.jpg", "w500")).isEqualTo("https://image.tmdb.org/t/p/w500/abc.jpg");
        assertThat(client.posterUrl(null, "w500")).isNull();
    }
}
