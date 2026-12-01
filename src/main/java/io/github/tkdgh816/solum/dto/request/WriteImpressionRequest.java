package io.github.tkdgh816.solum.dto.request;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WriteImpressionRequest(@NotNull String body, @NotNull @Size(max = 14) List<@NotNull Long> pointIds) {
}
