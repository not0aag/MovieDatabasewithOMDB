package com.alengeorge.moviedb.repository;

import com.alengeorge.moviedb.entity.MovieCollection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MovieCollectionRepository extends JpaRepository<MovieCollection, Long> {

    Optional<MovieCollection> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    List<MovieCollection> findAllByOrderBySystemCollectionDescNameAsc();

    @Query("select c from MovieCollection c left join fetch c.movies where c.id = :id")
    Optional<MovieCollection> findWithMovies(@Param("id") Long id);

    @Query("select distinct c from MovieCollection c left join fetch c.movies")
    List<MovieCollection> findAllWithMovies();
}
