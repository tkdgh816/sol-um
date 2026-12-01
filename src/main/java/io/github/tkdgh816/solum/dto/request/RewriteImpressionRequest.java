package io.github.tkdgh816.solum.dto.request;

import jakarta.validation.constraints.NotNull;

/** version은 고치기 전에 읽은 글의 버전입니다. */
public record RewriteImpressionRequest(@NotNull String body, int version) {
}
