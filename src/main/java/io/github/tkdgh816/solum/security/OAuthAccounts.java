package io.github.tkdgh816.solum.security;

import io.github.tkdgh816.solum.domain.member.LoginAccount;

import java.util.Locale;
import java.util.Map;

import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;

public final class OAuthAccounts {

	private OAuthAccounts() {
	}

	public static LoginAccount from(OAuth2AuthenticationToken token) {
		return from(token.getAuthorizedClientRegistrationId(), token.getPrincipal().getAttributes());
	}

	public static LoginAccount from(String registrationId, Map<String, Object> attributes) {
		Object id = switch (registrationId) {
			case "google" -> attributes.get("sub");
			case "kakao" -> attributes.get("id");
			case "naver" -> attributes.get("response") instanceof Map<?, ?> response ? response.get("id") : null;
			default -> null;
		};
		if (id == null || id.toString().isBlank()) {
			throw new IllegalStateException("계정 식별자를 확인할 수 없습니다: " + registrationId);
		}
		return new LoginAccount(registrationId.toUpperCase(Locale.ROOT), id.toString());
	}
}
