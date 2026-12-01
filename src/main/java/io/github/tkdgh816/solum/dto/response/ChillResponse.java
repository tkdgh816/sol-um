package io.github.tkdgh816.solum.dto.response;

import java.time.Instant;
import java.util.List;

import io.github.tkdgh816.solum.domain.chill.Chill;
import io.github.tkdgh816.solum.domain.chill.ChillPoint;
import io.github.tkdgh816.solum.domain.chill.MusicElement;
import io.github.tkdgh816.solum.domain.chill.Sentiment;

public record ChillResponse(long id, String key, int positionMs, Instant markedAt, List<PointResult> points,
		List<ImpressionResult> impressions) {

	public record PointResult(long id, Sentiment sentiment, MusicElement element) {
	}

	public record ImpressionResult(long id, String body, int version, List<Long> pointIds, int agreements,
			boolean hidden) {
	}

	public static ChillResponse from(Chill chill) {
		return new ChillResponse(chill.getId(), chill.getClientKey(), chill.getPositionMs(), chill.getMarkedAt(),
				chill.getPoints().stream().map(p -> new PointResult(p.getId(), p.getSentiment(), p.getMusicElement()))
						.toList(),
				chill.getImpressions().stream().map(i -> new ImpressionResult(i.getId(), i.getBody(),
						i.getBodyVersion(), i.getPoints().stream().map(ChillPoint::getId).toList(), i.getAgreementCount(), i.isHidden())).toList());
	}
}
