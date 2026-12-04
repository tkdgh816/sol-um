package io.github.tkdgh816.solum.service.catalog;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.tkdgh816.solum.domain.catalog.SearchSort;
import io.github.tkdgh816.solum.domain.catalog.SearchText;
import io.github.tkdgh816.solum.domain.common.NotFoundException;
import io.github.tkdgh816.solum.dto.response.AlbumDetailResponse;
import io.github.tkdgh816.solum.dto.response.AlbumResponse;
import io.github.tkdgh816.solum.dto.response.AlbumResult;
import io.github.tkdgh816.solum.dto.response.ArtistResult;
import io.github.tkdgh816.solum.dto.response.PageResponse;
import io.github.tkdgh816.solum.dto.response.TrackResponse;
import io.github.tkdgh816.solum.dto.response.TrackResult;
import io.github.tkdgh816.solum.repository.catalog.AlbumRepository;
import io.github.tkdgh816.solum.repository.catalog.AlbumTrackRepository;
import io.github.tkdgh816.solum.repository.catalog.CatalogSearchRepository;

@Service
@Transactional(readOnly = true)
public class CatalogService {

	private final AlbumRepository albums;
	private final AlbumTrackRepository tracks;
	private final CatalogSearchRepository search;

	public CatalogService(AlbumRepository albums, AlbumTrackRepository tracks, CatalogSearchRepository search) {
		this.albums = albums;
		this.tracks = tracks;
		this.search = search;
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

	/** offset부터 size건을 읽습니다. artist가 있으면 그 아티스트의 수록곡만 찾으며, 이때는 검색어가 없어도 됩니다. */
	public PageResponse<TrackResult> searchTracks(String query, String artist, SearchSort sort, int offset, int size) {
		List<String> words = SearchText.words(query);
		if (words.isEmpty() && artist == null) {
			return PageResponse.empty();
		}
		return PageResponse.of(search.tracks(words, artist, sort, offset, size + 1), size);
	}

	public PageResponse<ArtistResult> searchArtists(String query, SearchSort sort, int offset, int size) {
		List<String> words = SearchText.words(query);
		return words.isEmpty() ? PageResponse.empty() : PageResponse.of(search.artists(words, sort, offset, size + 1), size);
	}

	public PageResponse<AlbumResult> searchAlbums(String query, SearchSort sort, int offset, int size) {
		List<String> words = SearchText.words(query);
		return words.isEmpty() ? PageResponse.empty() : PageResponse.of(search.albums(words, sort, offset, size + 1), size);
	}
}
