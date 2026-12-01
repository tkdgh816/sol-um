package io.github.tkdgh816.solum.dto.request;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import io.github.tkdgh816.solum.domain.chill.MusicElement;
import io.github.tkdgh816.solum.domain.chill.Sentiment;

public record AddPointsRequest(@NotEmpty @Size(max = 14) List<@NotNull @Valid Item> points) {

	public record Item(@NotNull Sentiment sentiment, @NotNull MusicElement element) {
	}
}
