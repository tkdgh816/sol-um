package io.github.tkdgh816.solum.domain.chillmap;

import io.github.tkdgh816.solum.domain.chill.MusicElement;
import io.github.tkdgh816.solum.domain.chill.Point;
import io.github.tkdgh816.solum.domain.chill.Sentiment;
import io.github.tkdgh816.solum.domain.common.RuleViolation;

/** 둘 다 null이면 ‘전체’이고, 둘 다 있으면 특정 포인트입니다. */
public record MapFilter(Sentiment sentiment, MusicElement element) {

	public MapFilter {
		if ((sentiment == null) != (element == null)) {
			throw new RuleViolation("평가와 음악 요소를 함께 골라 주세요.");
		}
	}

	public boolean matches(Point point) {
		return sentiment == null || (point.sentiment() == sentiment && point.element() == element);
	}
}
