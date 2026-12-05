package io.github.tkdgh816.solum.domain.chillmap;

import io.github.tkdgh816.solum.domain.chill.MusicElement;
import io.github.tkdgh816.solum.domain.chill.Point;
import io.github.tkdgh816.solum.domain.chill.Sentiment;

/** 본문 없이 감상의 시점과 포인트만 담습니다. 지도가 미리보기할 감상을 고를 때 씁니다. */
public record ImpressionPointRecord(long id, int positionMs, Sentiment sentiment, MusicElement element) {

	public Point point() {
		return new Point(sentiment, element);
	}
}
