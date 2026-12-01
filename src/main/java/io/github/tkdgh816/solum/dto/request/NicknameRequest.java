package io.github.tkdgh816.solum.dto.request;

import jakarta.validation.constraints.NotNull;

public record NicknameRequest(@NotNull String nickname) {
}
