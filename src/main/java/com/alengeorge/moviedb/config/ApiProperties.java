package com.alengeorge.moviedb.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "moviedb")
public class ApiProperties {

    private String omdbApiKey = "";
    private String tmdbApiKey = "";
    private String omdbBaseUrl = "https://www.omdbapi.com/";
    private String tmdbBaseUrl = "https://api.themoviedb.org/3";
    private String tmdbImageBaseUrl = "https://image.tmdb.org/t/p";
    private Duration connectTimeout = Duration.ofSeconds(5);
    private Duration readTimeout = Duration.ofSeconds(8);

    public boolean hasOmdbKey() {
        return omdbApiKey != null && !omdbApiKey.isBlank();
    }

    public boolean hasTmdbKey() {
        return tmdbApiKey != null && !tmdbApiKey.isBlank();
    }

    public boolean liveMode() {
        return hasOmdbKey() || hasTmdbKey();
    }

    public String getOmdbApiKey() {
        return omdbApiKey;
    }

    public void setOmdbApiKey(String omdbApiKey) {
        this.omdbApiKey = omdbApiKey;
    }

    public String getTmdbApiKey() {
        return tmdbApiKey;
    }

    public void setTmdbApiKey(String tmdbApiKey) {
        this.tmdbApiKey = tmdbApiKey;
    }

    public String getOmdbBaseUrl() {
        return omdbBaseUrl;
    }

    public void setOmdbBaseUrl(String omdbBaseUrl) {
        this.omdbBaseUrl = omdbBaseUrl;
    }

    public String getTmdbBaseUrl() {
        return tmdbBaseUrl;
    }

    public void setTmdbBaseUrl(String tmdbBaseUrl) {
        this.tmdbBaseUrl = tmdbBaseUrl;
    }

    public String getTmdbImageBaseUrl() {
        return tmdbImageBaseUrl;
    }

    public void setTmdbImageBaseUrl(String tmdbImageBaseUrl) {
        this.tmdbImageBaseUrl = tmdbImageBaseUrl;
    }

    public Duration getConnectTimeout() {
        return connectTimeout;
    }

    public void setConnectTimeout(Duration connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public Duration getReadTimeout() {
        return readTimeout;
    }

    public void setReadTimeout(Duration readTimeout) {
        this.readTimeout = readTimeout;
    }
}
