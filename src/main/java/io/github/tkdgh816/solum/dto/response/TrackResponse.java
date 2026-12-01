package io.github.tkdgh816.solum.dto.response;

import io.github.tkdgh816.solum.domain.catalog.AlbumTrack;

public record TrackResponse(long id, long albumId, String title, String artistCredit, String albumTitle,
		String releaseDate, int trackCount, String youtubeVideoId) {

	public static TrackResponse from(AlbumTrack track) {
		return new TrackResponse(track.getId(), track.getAlbum().getId(), track.getTitle(), track.getArtistCredit(),
				track.getAlbum().getTitle(), track.getReleaseDate(), track.getAlbum().getTrackCount(),
				track.getYoutubeVideoId());
	}
}
