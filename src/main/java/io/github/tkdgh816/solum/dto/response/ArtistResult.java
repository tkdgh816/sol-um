package io.github.tkdgh816.solum.dto.response;

/** 곡 찾기에서 보여 주는 아티스트입니다. 수록곡의 아티스트 표기 하나이며, chillCount는 그 수록곡들에 남은 소름 수입니다. */
public record ArtistResult(String name, int trackCount, String coverVideoId, long chillCount) {
}
