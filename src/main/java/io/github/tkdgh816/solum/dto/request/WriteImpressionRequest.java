package io.github.tkdgh816.solum.dto.request;

import jakarta.validation.constraints.NotNull;

/** 감상은 소름의 포인트 전체에 관한 글이므로 포인트를 따로 고르지 않습니다. */
public record WriteImpressionRequest(@NotNull String body) {
}
