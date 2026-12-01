package io.github.tkdgh816.solum.domain.chill;

import io.github.tkdgh816.solum.domain.common.RuleViolation;

import java.text.BreakIterator;
import java.util.Locale;

/** 앞뒤 공백을 뺀 감상의 글. 화면에 보이는 문자 하나를 1자로 세어 500자까지입니다. */
public record ImpressionBody(String value) {

	private static final int MAX_CHARACTERS = 500;
	/** 결합 문자를 끝없이 붙인 글을 막는 저장 한도입니다. */
	private static final int MAX_CODE_UNITS = 10_000;

	public ImpressionBody {
		value = value == null ? "" : value.replace("\r\n", "\n").replace('\r', '\n').strip();
		if (value.isEmpty()) {
			throw new RuleViolation("감상을 적어 주세요.");
		}
		if (value.length() > MAX_CODE_UNITS || count(value) > MAX_CHARACTERS) {
			throw new RuleViolation("감상은 500자까지 쓸 수 있어요.");
		}
	}

	public static int count(String text) {
		BreakIterator characters = BreakIterator.getCharacterInstance(Locale.ROOT);
		characters.setText(text);
		int count = 0;
		while (characters.next() != BreakIterator.DONE) {
			count++;
		}
		return count;
	}
}
