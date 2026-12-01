package io.github.tkdgh816.solum.dto.response;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Slice;

public record PageResponse<T>(List<T> items, boolean hasNext) {

	public static <E, T> PageResponse<T> from(Slice<E> slice, Function<E, T> mapper) {
		return new PageResponse<>(slice.getContent().stream().map(mapper).toList(), slice.hasNext());
	}
}
