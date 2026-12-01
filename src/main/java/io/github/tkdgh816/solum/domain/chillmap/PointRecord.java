package io.github.tkdgh816.solum.domain.chillmap;

import io.github.tkdgh816.solum.domain.chill.MusicElement;
import io.github.tkdgh816.solum.domain.chill.Point;
import io.github.tkdgh816.solum.domain.chill.Sentiment;

public record PointRecord(long chillId, long memberId, int positionMs, Sentiment sentiment, MusicElement element) {

	public Point point() {
		return new Point(sentiment, element);
	}
}
