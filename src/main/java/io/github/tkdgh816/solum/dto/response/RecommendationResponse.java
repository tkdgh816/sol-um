package io.github.tkdgh816.solum.dto.response;

import java.util.List;

/** 공통 참여자 수는 추천을 보는 회원을 제외한 수입니다. */
public record RecommendationResponse(int segmentStartMs, int segmentEndMs, List<Item> tracks) {

	public record Item(TrackResponse track, long commonParticipants) {
	}
}
