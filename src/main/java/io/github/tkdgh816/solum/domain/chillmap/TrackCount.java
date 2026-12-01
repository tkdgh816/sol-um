package io.github.tkdgh816.solum.domain.chillmap;

/** 추천 수록곡과 그 곡에 ‘좋음’을 남긴 공통 참여자 수입니다. */
public record TrackCount(long trackId, long participants) {
}
