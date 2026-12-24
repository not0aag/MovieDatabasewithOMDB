package com.alengeorge.moviedb.service;

import com.alengeorge.moviedb.dto.PageResponse;
import com.alengeorge.moviedb.dto.Suggestion;
import com.alengeorge.moviedb.dto.TitleDetails;
import com.alengeorge.moviedb.dto.TitleSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class CatalogServiceDemoTest {

    @Autowired
    private CatalogService catalogService;

    @Test
    void demoFallbackCoversSearchSuggestDetailsAndDiscover() {
        assertThat(catalogService.status().mode()).isEqualTo("demo");

        PageResponse<TitleSummary> search = catalogService.search("godfather", 1, "movie", "1972");
        assertThat(search.content()).extracting(TitleSummary::imdbId).contains("tt0068646");

        List<Suggestion> suggestions = catalogService.suggest("spirit");
        assertThat(suggestions).extracting(Suggestion::title).contains("Spirited Away");

        TitleDetails details = catalogService.details("tt0245429");
        assertThat(details.title()).isEqualTo("Spirited Away");
        assertThat(details.plot()).isNotBlank();

        assertThat(catalogService.trending()).isNotEmpty();
        assertThat(catalogService.popular()).isNotEmpty();
    }
}
