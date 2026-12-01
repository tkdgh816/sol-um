package io.github.tkdgh816.solum.service.catalog;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.tkdgh816.solum.domain.catalog.AlbumTrack;
import io.github.tkdgh816.solum.domain.catalog.SearchText;
import io.github.tkdgh816.solum.domain.common.NotFoundException;
import io.github.tkdgh816.solum.dto.response.AlbumDetailResponse;
import io.github.tkdgh816.solum.dto.response.AlbumResponse;
import io.github.tkdgh816.solum.dto.response.PageResponse;
import io.github.tkdgh816.solum.dto.response.TrackResponse;
import io.github.tkdgh816.solum.repository.catalog.AlbumRepository;
import io.github.tkdgh816.solum.repository.catalog.AlbumTrackRepository;
import io.github.tkdgh816.solum.repository.catalog.CatalogSpecifications;

@Service
@Transactional(readOnly = true)
public class CatalogService {

	private static final int PAGE_SIZE = 20;

	private final AlbumRepository albums;
	private final AlbumTrackRepository tracks;

	public CatalogService(AlbumRepository albums, AlbumTrackRepository tracks) {
		this.albums = albums;
		this.tracks = tracks;
	}

	public TrackResponse track(long id) {
		return tracks.findWithAlbumById(id).map(TrackResponse::from).orElseThrow(NotFoundException::new);
	}

	public void requireTrack(long id) {
		if (!tracks.existsById(id)) {
			throw new NotFoundException();
		}
	}

	public AlbumDetailResponse album(long id) {
		AlbumResponse album = albums.findById(id).map(AlbumResponse::from).orElseThrow(NotFoundException::new);
		return new AlbumDetailResponse(album, tracks.findByAlbumIdOrderByTitleKeyAscTitleAscIdAsc(id).stream()
				.map(TrackResponse::from).toList());
	}

	public Map<Long, TrackResponse> tracks(Collection<Long> ids) {
		return tracks.findWithAlbumByIdIn(ids).stream().map(TrackResponse::from)
				.collect(Collectors.toMap(TrackResponse::id, Function.identity()));
	}

	public PageResponse<TrackResponse> searchTracks(String query, int page) {
		Specification<AlbumTrack> matching = CatalogSpecifications.matching(query, "titleKey", "title", "artistCredit",
				"id");
		return search(tracks, matching.and(CatalogSpecifications.fetching("album")), query, page, TrackResponse::from);
	}

	public PageResponse<AlbumResponse> searchAlbums(String query, int page) {
		return search(albums, CatalogSpecifications.matching(query, "titleKey", "title", "artistLabel", "id"), query,
				page, AlbumResponse::from);
	}

	/** 전체 건수를 세지 않고 다음 쪽이 있는지만 확인합니다. */
	private static <E, T> PageResponse<T> search(JpaSpecificationExecutor<E> repository,
			Specification<E> specification, String query, int page, Function<E, T> mapper) {
		if (SearchText.words(query).isEmpty()) {
			return new PageResponse<>(List.of(), false);
		}
		return PageResponse.from(repository.findBy(specification, q -> q.slice(PageRequest.of(page, PAGE_SIZE))),
				mapper);
	}
}
