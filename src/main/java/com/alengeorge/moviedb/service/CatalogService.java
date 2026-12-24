package com.alengeorge.moviedb.service;

import com.alengeorge.moviedb.catalog.DemoCatalog;
import com.alengeorge.moviedb.catalog.DemoMovie;
import com.alengeorge.moviedb.client.OmdbClient;
import com.alengeorge.moviedb.client.TmdbClient;
import com.alengeorge.moviedb.config.ApiProperties;
import com.alengeorge.moviedb.dto.PageResponse;
import com.alengeorge.moviedb.dto.StatusResponse;
import com.alengeorge.moviedb.dto.Suggestion;
import com.alengeorge.moviedb.dto.TitleDetails;
import com.alengeorge.moviedb.dto.TitleSummary;
import com.alengeorge.moviedb.entity.LibraryEntry;
import com.alengeorge.moviedb.exception.NotFoundException;
import com.alengeorge.moviedb.repository.LibraryEntryRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class CatalogService {

    private final ApiProperties properties;
    private final OmdbClient omdbClient;
    private final TmdbClient tmdbClient;
    private final DemoCatalog demoCatalog;
    private final LibraryEntryRepository libraryEntryRepository;

    public CatalogService(
            ApiProperties properties,
            OmdbClient omdbClient,
            TmdbClient tmdbClient,
            DemoCatalog demoCatalog,
            LibraryEntryRepository libraryEntryRepository
    ) {
        this.properties = properties;
        this.omdbClient = omdbClient;
        this.tmdbClient = tmdbClient;
        this.demoCatalog = demoCatalog;
        this.libraryEntryRepository = libraryEntryRepository;
    }

    public StatusResponse status() {
        String mode = properties.liveMode() ? "live" : "demo";
        return new StatusResponse(mode, properties.hasOmdbKey(), properties.hasTmdbKey(), demoCatalog.size());
    }

    public PageResponse<TitleSummary> search(String query, int page, String type, String year) {
        int safePage = Math.max(page, 1);
        if (properties.hasOmdbKey()) {
            Optional<JsonNode> omdb = omdbClient.search(query, safePage, type, year);
            if (omdb.isPresent() && omdb.get().has("Search")) {
                List<TitleSummary> results = new ArrayList<>();
                omdb.get().get("Search").forEach(node -> results.add(fromOmdbSummary(node)));
                int total = parseInt(text(omdb.get(), "totalResults"), results.size());
                int totalPages = Math.max(1, (int) Math.ceil(total / 10.0));
                return new PageResponse<>(results, safePage, 10, total, totalPages);
            }
        }
        if (properties.hasTmdbKey()) {
            Optional<JsonNode> tmdb = tmdbClient.searchMulti(query, safePage);
            if (tmdb.isPresent() && tmdb.get().has("results")) {
                List<TitleSummary> results = new ArrayList<>();
                tmdb.get().get("results").forEach(node -> {
                    TitleSummary summary = fromTmdbSummary(node);
                    if (summary != null && matchesType(summary.type(), type) && matchesYear(summary.year(), year)) {
                        results.add(summary);
                    }
                });
                int total = tmdb.get().path("total_results").asInt(results.size());
                int totalPages = Math.max(1, tmdb.get().path("total_pages").asInt(1));
                return new PageResponse<>(results, safePage, 20, total, totalPages);
            }
        }
        return demoSearch(query, safePage, type, year);
    }

    public List<Suggestion> suggest(String query) {
        if (query == null || query.trim().length() < 2) {
            return List.of();
        }
        if (properties.hasTmdbKey()) {
            Optional<JsonNode> tmdb = tmdbClient.searchMulti(query.trim(), 1);
            if (tmdb.isPresent() && tmdb.get().has("results")) {
                List<Suggestion> suggestions = new ArrayList<>();
                for (JsonNode node : tmdb.get().get("results")) {
                    TitleSummary summary = fromTmdbSummary(node);
                    if (summary != null) {
                        suggestions.add(new Suggestion(summary.imdbId(), summary.tmdbId(), summary.title(), summary.year(), summary.type(), summary.poster()));
                    }
                    if (suggestions.size() == 8) {
                        break;
                    }
                }
                if (!suggestions.isEmpty()) {
                    return suggestions;
                }
            }
        }
        if (properties.hasOmdbKey()) {
            Optional<JsonNode> omdb = omdbClient.search(query.trim(), 1, null, null);
            if (omdb.isPresent() && omdb.get().has("Search")) {
                List<Suggestion> suggestions = new ArrayList<>();
                omdb.get().get("Search").forEach(node -> {
                    TitleSummary summary = fromOmdbSummary(node);
                    suggestions.add(new Suggestion(summary.imdbId(), summary.tmdbId(), summary.title(), summary.year(), summary.type(), summary.poster()));
                });
                return suggestions.stream().limit(8).toList();
            }
        }
        return demoCatalog.search(query, null, null).stream()
                .limit(8)
                .map(movie -> new Suggestion(movie.imdbId(), null, movie.title(), movie.year(), movie.type(), movie.poster()))
                .toList();
    }

    public TitleDetails details(String id) {
        TitleDetails details = resolveDetails(id)
                .orElseThrow(() -> new NotFoundException("Title not found: " + id));
        return withLibraryState(details);
    }

    public Optional<TitleDetails> resolveDetails(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        if (id.startsWith("tmdb-")) {
            return tmdbDetails(id.substring(5));
        }
        Optional<TitleDetails> omdb = omdbDetails(id);
        if (omdb.isPresent()) {
            return omdb;
        }
        Optional<TitleDetails> tmdb = tmdbFindByImdb(id);
        if (tmdb.isPresent()) {
            return tmdb;
        }
        return demoCatalog.findByImdbId(id).map(this::fromDemo);
    }

    public List<TitleSummary> trending() {
        if (properties.hasTmdbKey()) {
            Optional<JsonNode> tmdb = tmdbClient.trending();
            if (tmdb.isPresent() && tmdb.get().has("results")) {
                return mapTmdbList(tmdb.get().get("results"));
            }
        }
        return demoCatalog.trending().stream().map(this::fromDemoSummary).toList();
    }

    public List<TitleSummary> popular() {
        if (properties.hasTmdbKey()) {
            Optional<JsonNode> tmdb = tmdbClient.popular();
            if (tmdb.isPresent() && tmdb.get().has("results")) {
                return mapTmdbList(tmdb.get().get("results"));
            }
        }
        return demoCatalog.popular().stream().map(this::fromDemoSummary).toList();
    }

    private PageResponse<TitleSummary> demoSearch(String query, int page, String type, String year) {
        Integer yearValue = parseYear(year);
        List<DemoMovie> matches = demoCatalog.search(query, type, yearValue);
        int size = 12;
        int from = Math.min((page - 1) * size, matches.size());
        int to = Math.min(from + size, matches.size());
        List<TitleSummary> content = matches.subList(from, to).stream().map(this::fromDemoSummary).toList();
        int totalPages = Math.max(1, (int) Math.ceil(matches.size() / (double) size));
        return new PageResponse<>(content, page, size, matches.size(), totalPages);
    }

    private Optional<TitleDetails> omdbDetails(String imdbId) {
        return omdbClient.findById(imdbId).map(node -> enrichWithTmdb(fromOmdbDetails(node)));
    }

    private Optional<TitleDetails> tmdbFindByImdb(String imdbId) {
        Optional<JsonNode> found = tmdbClient.findByImdbId(imdbId);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        JsonNode movies = found.get().path("movie_results");
        if (movies.isArray() && !movies.isEmpty()) {
            return tmdbDetails(movies.get(0).path("id").asText());
        }
        JsonNode tv = found.get().path("tv_results");
        if (tv.isArray() && !tv.isEmpty()) {
            TitleSummary summary = fromTmdbSummary(tv.get(0));
            if (summary == null) {
                return Optional.empty();
            }
            return Optional.of(new TitleDetails(
                    imdbId, summary.tmdbId(), summary.title(), summary.year(), summary.type(),
                    null, null, summary.genre(), null, null, text(tv.get(0), "overview"),
                    summary.poster(), tmdbClient.posterUrl(text(tv.get(0), "backdrop_path"), "w1280"),
                    summary.imdbRating(), null, null, null, false, null
            ));
        }
        return Optional.empty();
    }

    private Optional<TitleDetails> tmdbDetails(String tmdbId) {
        Optional<JsonNode> node = tmdbClient.movieDetails(tmdbId);
        if (node.isEmpty()) {
            return Optional.empty();
        }
        JsonNode movie = node.get();
        String imdbId = text(movie.path("external_ids"), "imdb_id");
        if (imdbId == null || imdbId.isBlank()) {
            imdbId = "tmdb-" + tmdbId;
        }
        if (properties.hasOmdbKey() && imdbId.startsWith("tt")) {
            Optional<TitleDetails> omdb = omdbDetails(imdbId);
            if (omdb.isPresent()) {
                return omdb;
            }
        }
        String trailer = trailerFromTmdb(movie.path("videos"));
        String director = crewName(movie.path("credits"), "Director");
        String actors = castNames(movie.path("credits"));
        Integer runtime = movie.path("runtime").isNumber() ? movie.path("runtime").asInt() : null;
        return Optional.of(new TitleDetails(
                imdbId,
                tmdbId,
                firstNonBlank(text(movie, "title"), text(movie, "name")),
                yearFrom(firstNonBlank(text(movie, "release_date"), text(movie, "first_air_date"))),
                "movie",
                null,
                runtime == null ? null : runtime + " min",
                genresFromTmdb(movie.path("genres")),
                director,
                actors,
                text(movie, "overview"),
                tmdbClient.posterUrl(text(movie, "poster_path"), "w500"),
                tmdbClient.posterUrl(text(movie, "backdrop_path"), "w1280"),
                movie.path("vote_average").isNumber() ? round(movie.path("vote_average").asDouble()) : null,
                null,
                null,
                trailer,
                false,
                null
        ));
    }

    private TitleDetails enrichWithTmdb(TitleDetails details) {
        if (!properties.hasTmdbKey() || details.imdbId() == null || !details.imdbId().startsWith("tt")) {
            return details;
        }
        Optional<JsonNode> found = tmdbClient.findByImdbId(details.imdbId());
        if (found.isEmpty()) {
            return details;
        }
        JsonNode movies = found.get().path("movie_results");
        if (!movies.isArray() || movies.isEmpty()) {
            return details;
        }
        String tmdbId = movies.get(0).path("id").asText();
        Optional<JsonNode> full = tmdbClient.movieDetails(tmdbId);
        String backdrop = tmdbClient.posterUrl(text(movies.get(0), "backdrop_path"), "w1280");
        String trailer = full.map(node -> trailerFromTmdb(node.path("videos"))).orElse(null);
        String poster = usablePoster(details.poster())
                ? details.poster()
                : tmdbClient.posterUrl(text(movies.get(0), "poster_path"), "w500");
        return new TitleDetails(
                details.imdbId(), tmdbId, details.title(), details.year(), details.type(), details.rated(),
                details.runtime(), details.genre(), details.director(), details.actors(), details.plot(),
                poster, backdrop, details.imdbRating(), details.metascore(), details.rottenTomatoes(),
                trailer, details.inLibrary(), details.libraryId()
        );
    }

    private TitleDetails withLibraryState(TitleDetails details) {
        Optional<LibraryEntry> entry = libraryEntryRepository.findByImdbIdIgnoreCase(details.imdbId());
        return new TitleDetails(
                details.imdbId(), details.tmdbId(), details.title(), details.year(), details.type(), details.rated(),
                details.runtime(), details.genre(), details.director(), details.actors(), details.plot(),
                details.poster(), details.backdrop(), details.imdbRating(), details.metascore(), details.rottenTomatoes(),
                details.trailerUrl(), entry.isPresent(), entry.map(LibraryEntry::getId).orElse(null)
        );
    }

    private List<TitleSummary> mapTmdbList(JsonNode results) {
        List<TitleSummary> list = new ArrayList<>();
        for (JsonNode node : results) {
            TitleSummary summary = fromTmdbSummary(node);
            if (summary != null) {
                list.add(summary);
            }
            if (list.size() == 18) {
                break;
            }
        }
        return list;
    }

    private TitleSummary fromOmdbSummary(JsonNode node) {
        return new TitleSummary(
                text(node, "imdbID"),
                null,
                text(node, "Title"),
                parseYear(text(node, "Year")),
                text(node, "Type"),
                posterOrNull(text(node, "Poster")),
                null,
                null
        );
    }

    private TitleDetails fromOmdbDetails(JsonNode node) {
        return new TitleDetails(
                text(node, "imdbID"),
                null,
                text(node, "Title"),
                parseYear(text(node, "Year")),
                text(node, "Type"),
                naToNull(text(node, "Rated")),
                naToNull(text(node, "Runtime")),
                naToNull(text(node, "Genre")),
                naToNull(text(node, "Director")),
                naToNull(text(node, "Actors")),
                naToNull(text(node, "Plot")),
                posterOrNull(text(node, "Poster")),
                null,
                parseDouble(text(node, "imdbRating")),
                parseIntOrNull(text(node, "Metascore")),
                rottenTomatoes(node.path("Ratings")),
                null,
                false,
                null
        );
    }

    private TitleSummary fromTmdbSummary(JsonNode node) {
        String mediaType = text(node, "media_type");
        if ("person".equals(mediaType)) {
            return null;
        }
        String type = "tv".equals(mediaType) ? "series" : "movie";
        String tmdbId = node.path("id").asText(null);
        return new TitleSummary(
                tmdbId == null ? null : "tmdb-" + tmdbId,
                tmdbId,
                firstNonBlank(text(node, "title"), text(node, "name")),
                yearFrom(firstNonBlank(text(node, "release_date"), text(node, "first_air_date"))),
                type,
                tmdbClient.posterUrl(text(node, "poster_path"), "w500"),
                node.path("vote_average").isNumber() ? round(node.path("vote_average").asDouble()) : null,
                null
        );
    }

    private TitleSummary fromDemoSummary(DemoMovie movie) {
        return new TitleSummary(movie.imdbId(), null, movie.title(), movie.year(), movie.type(), movie.poster(), movie.imdbRating(), movie.genre());
    }

    private TitleDetails fromDemo(DemoMovie movie) {
        return new TitleDetails(
                movie.imdbId(), null, movie.title(), movie.year(), movie.type(), movie.rated(), movie.runtime(),
                movie.genre(), movie.director(), movie.actors(), movie.plot(), movie.poster(), movie.backdrop(),
                movie.imdbRating(), movie.metascore(), movie.rottenTomatoes(), movie.trailerUrl(), false, null
        );
    }

    private static boolean matchesType(String actual, String expected) {
        return expected == null || expected.isBlank() || expected.equalsIgnoreCase(actual);
    }

    private static boolean matchesYear(Integer actual, String expected) {
        Integer year = parseYear(expected);
        return year == null || year.equals(actual);
    }

    private static String rottenTomatoes(JsonNode ratings) {
        if (ratings == null || !ratings.isArray()) {
            return null;
        }
        for (JsonNode rating : ratings) {
            if ("Rotten Tomatoes".equalsIgnoreCase(text(rating, "Source"))) {
                return text(rating, "Value");
            }
        }
        return null;
    }

    private static String trailerFromTmdb(JsonNode videos) {
        JsonNode results = videos.path("results");
        if (!results.isArray()) {
            return null;
        }
        for (JsonNode video : results) {
            if ("YouTube".equalsIgnoreCase(text(video, "site")) && "Trailer".equalsIgnoreCase(text(video, "type"))) {
                return "https://www.youtube.com/watch?v=" + text(video, "key");
            }
        }
        return null;
    }

    private static String crewName(JsonNode credits, String job) {
        JsonNode crew = credits.path("crew");
        if (!crew.isArray()) {
            return null;
        }
        for (JsonNode person : crew) {
            if (job.equalsIgnoreCase(text(person, "job"))) {
                return text(person, "name");
            }
        }
        return null;
    }

    private static String castNames(JsonNode credits) {
        JsonNode cast = credits.path("cast");
        if (!cast.isArray()) {
            return null;
        }
        List<String> names = new ArrayList<>();
        for (JsonNode person : cast) {
            names.add(text(person, "name"));
            if (names.size() == 5) {
                break;
            }
        }
        return names.isEmpty() ? null : String.join(", ", names);
    }

    private static String genresFromTmdb(JsonNode genres) {
        if (!genres.isArray()) {
            return null;
        }
        List<String> names = new ArrayList<>();
        genres.forEach(genre -> names.add(text(genre, "name")));
        return names.isEmpty() ? null : String.join(", ", names);
    }

    private static boolean usablePoster(String poster) {
        return poster != null && !poster.isBlank() && !"N/A".equalsIgnoreCase(poster);
    }

    private static String posterOrNull(String poster) {
        return usablePoster(poster) ? poster : null;
    }

    private static String naToNull(String value) {
        return value == null || value.isBlank() || "N/A".equalsIgnoreCase(value) ? null : value;
    }

    private static String text(JsonNode node, String field) {
        if (node == null || node.isMissingNode()) {
            return null;
        }
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static String firstNonBlank(String first, String second) {
        return first != null && !first.isBlank() ? first : second;
    }

    private static Integer parseYear(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String digits = value.replaceAll("[^0-9].*$", "");
        if (digits.length() >= 4) {
            try {
                return Integer.parseInt(digits.substring(0, 4));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private static Integer yearFrom(String date) {
        return parseYear(date);
    }

    private static Double parseDouble(String value) {
        try {
            return value == null || "N/A".equalsIgnoreCase(value) ? null : Double.parseDouble(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Integer parseIntOrNull(String value) {
        try {
            return value == null || "N/A".equalsIgnoreCase(value) ? null : Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static int parseInt(String value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
