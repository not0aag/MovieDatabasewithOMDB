package com.alengeorge.moviedb.repository;

import com.alengeorge.moviedb.entity.LibraryEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface LibraryEntryRepository extends JpaRepository<LibraryEntry, Long>, JpaSpecificationExecutor<LibraryEntry> {

    Optional<LibraryEntry> findByImdbIdIgnoreCase(String imdbId);

    boolean existsByImdbIdIgnoreCase(String imdbId);

    List<LibraryEntry> findTop12ByOrderByAddedAtDesc();

    @Query("select distinct e.genre from LibraryEntry e where e.genre is not null")
    List<String> findDistinctGenres();
}
