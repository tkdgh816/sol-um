package io.github.tkdgh816.solum.dto.response;

import java.util.List;

public record AlbumDetailResponse(AlbumResponse album, List<TrackResponse> tracks) {
}
