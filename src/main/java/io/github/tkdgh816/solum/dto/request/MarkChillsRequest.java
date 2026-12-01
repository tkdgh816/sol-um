package io.github.tkdgh816.solum.dto.request;

import java.time.Instant;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MarkChillsRequest(@NotEmpty @Size(max = 500) List<@NotNull @Valid Item> chills) {

	private static final int DAY_MS = 24 * 60 * 60 * 1000;

	/** key는 화면이 소름을 남길 때 만든 값입니다. */
	public record Item(@NotNull @Pattern(regexp = "[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}") String key,
			@Min(0) @Max(DAY_MS) int positionMs, @NotNull Instant markedAt) {
	}
}
