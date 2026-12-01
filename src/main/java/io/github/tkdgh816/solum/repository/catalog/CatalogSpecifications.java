package io.github.tkdgh816.solum.repository.catalog;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import io.github.tkdgh816.solum.domain.catalog.SearchText;

/** 검색어의 단어가 모두 있는 결과를 완전 일치, 앞부분 일치, 나머지 순으로 찾습니다. */
public final class CatalogSpecifications {

	private static final char ESCAPE = '!';

	private CatalogSpecifications() {
	}

	/** thenBy는 같은 순위에서 비교할 항목입니다. */
	public static <T> Specification<T> matching(String query, String... thenBy) {
		return (root, criteria, cb) -> {
			String whole = SearchText.key(query);
			List<Order> orders = new ArrayList<>();
			orders.add(cb.asc(cb.<Integer>selectCase().when(cb.equal(root.get("titleKey"), whole), 0)
					.when(cb.like(root.get("titleKey"), SearchText.escapeLike(whole) + "%", ESCAPE), 1).otherwise(2)));
			for (String property : thenBy) {
				orders.add(cb.asc(root.get(property)));
			}
			criteria.orderBy(orders);
			return cb.and(SearchText.words(query).stream()
					.map(word -> cb.like(root.get("searchText"), "%" + SearchText.escapeLike(word) + "%", ESCAPE))
					.toArray(Predicate[]::new));
		};
	}

	/** 수록곡을 앨범과 함께 읽습니다. */
	public static <T> Specification<T> fetching(String association) {
		return (root, criteria, cb) -> {
			root.fetch(association);
			return cb.conjunction();
		};
	}
}
