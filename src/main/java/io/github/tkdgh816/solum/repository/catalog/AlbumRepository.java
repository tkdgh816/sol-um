package io.github.tkdgh816.solum.repository.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import io.github.tkdgh816.solum.domain.catalog.Album;

public interface AlbumRepository extends JpaRepository<Album, Long> {
}
