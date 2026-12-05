package io.github.tkdgh816.solum.dto.response;

/**
 * 첫 화면의 ‘지금 소름이 모인 순간’ 하나입니다. 수록곡에서 참여자가 가장 많은 구간과, 그 구간의 공감순 첫 감상입니다.
 * 감상이 없는 구간이면 impression은 null입니다.
 */
public record MomentResponse(TrackResponse track, int startMs, int participants, MapImpressionResponse impression) {

	/** 감상실과 같은 m:ss 형식의 구간 시작 시각입니다. */
	public String time() {
		int seconds = startMs / 1000;
		return "%d:%02d".formatted(seconds / 60, seconds % 60);
	}
}
