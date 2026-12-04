package io.github.tkdgh816.solum.dto.response;

/** 곡 찾기에서 보여 주는 앨범입니다. chillCount는 이 앨범의 수록곡에 남은 소름 수입니다. */
public record AlbumResult(long id, String title, String artistLabel, String releaseDate, int trackCount,
		String coverVideoId, long chillCount) {
}
