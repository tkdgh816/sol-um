package io.github.tkdgh816.solum.domain.catalog;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * 대소문자와 띄어쓰기 차이를 없앤 검색용 글자입니다. db/load-catalog.sql이 title_key와 search_text를 만드는 규칙과 같아야
 * 하므로, 한쪽을 바꾸면 다른 쪽도 바꾸고 수록곡을 다시 적재합니다.
 */
public final class SearchText {

	private SearchText() {
	}

	public static String key(String text) {
		return text.toLowerCase(Locale.ROOT).replaceAll("[\\s\\p{Z}]+", "");
	}

	public static List<String> words(String query) {
		return Arrays.stream(query.split("[\\s\\p{Z}]+")).map(SearchText::key).filter(w -> !w.isEmpty()).distinct().limit(10)
				.toList();
	}

	public static String escapeLike(String text) {
		return text.replace("!", "!!").replace("%", "!%").replace("_", "!_");
	}
}
