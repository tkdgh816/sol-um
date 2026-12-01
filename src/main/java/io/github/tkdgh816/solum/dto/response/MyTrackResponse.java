package io.github.tkdgh816.solum.dto.response;

import java.time.Instant;

public record MyTrackResponse(TrackResponse track, long chillCount, Instant lastMarkedAt) {
}
