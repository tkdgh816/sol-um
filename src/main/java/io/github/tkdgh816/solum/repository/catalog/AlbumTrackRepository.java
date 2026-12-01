package io.github.tkdgh816.solum.repository.catalog;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import io.github.tkdgh816.solum.domain.catalog.AlbumTrack;

public interface AlbumTrackRepository extends JpaRepository<AlbumTrack, Long>, JpaSpecificationExecutor<AlbumTrack> {

	@EntityGraph(attributePaths = "album")
	Optional<AlbumTrack> findWithAlbumById(Long id);

	@EntityGraph(attributePaths = "album")
	List<AlbumTrack> findWithAlbumByIdIn(Collection<Long> ids);

	@EntityGraph(attributePaths = "album")
	List<AlbumTrack> findByAlbumIdOrderByTitleKeyAscTitleAscIdAsc(Long albumId);
}
