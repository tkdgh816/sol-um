package io.github.tkdgh816.solum.dto.response;

import io.github.tkdgh816.solum.domain.catalog.Album;

public record AlbumResponse(long id, String title, String artistLabel, String releaseDate, int trackCount,
		String coverVideoId) {

	public static AlbumResponse from(Album album) {
		return new AlbumResponse(album.getId(), album.getTitle(), album.getArtistLabel(), album.getReleaseDate(),
				album.getTrackCount(), album.getCoverVideoId());
	}
}
