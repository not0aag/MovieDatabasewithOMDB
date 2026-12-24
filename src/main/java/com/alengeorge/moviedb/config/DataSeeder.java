package com.alengeorge.moviedb.config;

import com.alengeorge.moviedb.entity.MovieCollection;
import com.alengeorge.moviedb.repository.MovieCollectionRepository;
import com.alengeorge.moviedb.service.CollectionService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataSeeder implements ApplicationRunner {

    private final MovieCollectionRepository collectionRepository;

    public DataSeeder(MovieCollectionRepository collectionRepository) {
        this.collectionRepository = collectionRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seed(CollectionService.WATCHLIST, "Titles you still want to see");
        seed(CollectionService.FAVORITES, "Movies you marked as favorites");
        seed(CollectionService.WATCHED, "Movies you have already watched");
    }

    private void seed(String name, String description) {
        if (collectionRepository.existsByNameIgnoreCase(name)) {
            return;
        }
        MovieCollection collection = new MovieCollection();
        collection.setName(name);
        collection.setDescription(description);
        collection.setSystemCollection(true);
        collectionRepository.save(collection);
    }
}
