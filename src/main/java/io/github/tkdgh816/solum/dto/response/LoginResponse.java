package io.github.tkdgh816.solum.dto.response;

/** 처음 로그인한 계정이면 닉네임을 정해야 하며, 그때까지 토큰은 없습니다. */
public record LoginResponse(boolean nicknameRequired, TokenResponse tokens) {

	public static LoginResponse completed(TokenResponse tokens) {
		return new LoginResponse(false, tokens);
	}

	public static LoginResponse requiresNickname() {
		return new LoginResponse(true, null);
	}
}
