package io.github.tkdgh816.solum.dto.response;

/** 곡 찾기에서 보여 주는 수록곡입니다. chillCount는 이 수록곡에 남은 소름 수입니다. */
public record TrackResult(long id, long albumId, String title, String artistCredit, String albumTitle,
		String releaseDate, int trackCount, String youtubeVideoId, long chillCount) {
}
