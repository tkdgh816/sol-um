package io.github.tkdgh816.solum.dto.request;

import jakarta.validation.constraints.NotNull;

import io.github.tkdgh816.solum.domain.chill.ReportReason;

public record ReportRequest(@NotNull ReportReason reason) {
}
