package io.github.tkdgh816.solum.dto.response;

import java.time.Instant;
import java.util.List;

import io.github.tkdgh816.solum.domain.chill.Chill;
import io.github.tkdgh816.solum.domain.chill.Impression;
import io.github.tkdgh816.solum.domain.chill.MusicElement;
import io.github.tkdgh816.solum.domain.chill.Sentiment;

/** impression은 감상이 없으면 null입니다. 감상은 소름의 포인트 전체에 관한 글입니다. */
public record ChillResponse(long id, String key, int positionMs, Instant markedAt, List<PointResult> points,
		ImpressionResult impression) {

	public record PointResult(long id, Sentiment sentiment, MusicElement element) {
	}

	public record ImpressionResult(long id, String body, int version, int agreements, boolean hidden) {

		static ImpressionResult from(Impression impression) {
			return impression == null ? null
					: new ImpressionResult(impression.getId(), impression.getBody(), impression.getBodyVersion(),
							impression.getAgreementCount(), impression.isHidden());
		}
	}

	public static ChillResponse from(Chill chill) {
		return new ChillResponse(chill.getId(), chill.getClientKey(), chill.getPositionMs(), chill.getMarkedAt(),
				chill.getPoints().stream().map(p -> new PointResult(p.getId(), p.getSentiment(), p.getMusicElement()))
						.toList(),
				ImpressionResult.from(chill.getImpression()));
	}
}
