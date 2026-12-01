package io.github.tkdgh816.solum.domain.chillmap;

import io.github.tkdgh816.solum.domain.chill.MusicElement;
import io.github.tkdgh816.solum.domain.chill.Point;
import io.github.tkdgh816.solum.domain.chill.Sentiment;

public record ImpressionRecord(long id, long memberId, int positionMs, String nickname, String body, int bodyVersion,
		Sentiment sentiment, MusicElement element) {

	public Point point() {
		return new Point(sentiment, element);
	}
}
