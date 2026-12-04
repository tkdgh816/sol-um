package io.github.tkdgh816.solum.dto.response;

import java.util.List;

public record PageResponse<T>(List<T> items, boolean hasNext) {

	public static <T> PageResponse<T> empty() {
		return new PageResponse<>(List.of(), false);
	}

	/** fetched는 size보다 하나 더 읽은 결과입니다. 넘치는 하나는 다음 쪽이 있다는 표시로만 씁니다. */
	public static <T> PageResponse<T> of(List<T> fetched, int size) {
		return fetched.size() > size ? new PageResponse<>(fetched.subList(0, size), true)
				: new PageResponse<>(fetched, false);
	}
}
