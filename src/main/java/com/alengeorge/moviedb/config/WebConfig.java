package com.alengeorge.moviedb.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/search").setViewName("forward:/index.html");
        registry.addViewController("/library").setViewName("forward:/index.html");
        registry.addViewController("/collections").setViewName("forward:/index.html");
        registry.addViewController("/collections/{id}").setViewName("forward:/index.html");
        registry.addViewController("/stats").setViewName("forward:/index.html");
        registry.addViewController("/title/{id}").setViewName("forward:/index.html");
    }
}
