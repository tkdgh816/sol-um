package io.github.tkdgh816.solum.domain.chill;

import java.time.Instant;

/** 회원이 소름을 남긴 수록곡 하나의 요약입니다. */
public record MyTrackRecord(long trackId, long chillCount, Instant lastMarkedAt) {
}
