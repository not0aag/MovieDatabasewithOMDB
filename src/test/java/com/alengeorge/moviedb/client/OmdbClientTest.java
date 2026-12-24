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
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.hamcrest.Matchers.containsString;

class OmdbClientTest {

    private MockRestServiceServer server;
    private OmdbClient client;
    private ApiProperties properties;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        properties = new ApiProperties();
        properties.setOmdbApiKey("test-key");
        properties.setOmdbBaseUrl("https://www.omdbapi.com/");
        client = new OmdbClient(builder.build(), properties);
    }

    @Test
    void searchReturnsPayloadOnSuccess() {
        server.expect(requestTo(containsString("https://www.omdbapi.com/")))
                .andRespond(withSuccess("{\"Response\":\"True\",\"Search\":[{\"Title\":\"Inception\",\"imdbID\":\"tt1375666\"}],\"totalResults\":\"1\"}", MediaType.APPLICATION_JSON));

        Optional<JsonNode> result = client.search("Inception", 1, null, null);

        assertThat(result).isPresent();
        assertThat(result.get().path("Search").get(0).path("imdbID").asText()).isEqualTo("tt1375666");
        server.verify();
    }

    @Test
    void findByIdReturnsEmptyWhenOmdbReportsFalse() {
        server.expect(requestTo(containsString("i=tt0000000")))
                .andRespond(withSuccess("{\"Response\":\"False\",\"Error\":\"Movie not found!\"}", MediaType.APPLICATION_JSON));

        assertThat(client.findById("tt0000000")).isEmpty();
        server.verify();
    }

    @Test
    void searchReturnsEmptyOnServerError() {
        server.expect(requestTo(containsString("s=Broken")))
                .andRespond(withServerError());

        assertThat(client.search("Broken", 1, null, null)).isEmpty();
        server.verify();
    }

    @Test
    void skipsNetworkWhenKeyMissing() {
        properties.setOmdbApiKey("");
        assertThat(client.search("Inception", 1, null, null)).isEmpty();
    }
}
