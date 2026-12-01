package io.github.tkdgh816.solum.security;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import io.github.tkdgh816.solum.config.AuthProperties;
import io.github.tkdgh816.solum.service.auth.JwtService;

/** 외부 로그인을 시작할 때의 값을 세션 대신 서명한 쿠키에 보관합니다. */
@Component
public class CookieAuthorizationRequestRepository
		implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

	private static final String USE = "oauth";

	private static final String COOKIE = "SOLUM_OAUTH";
	private static final String PATH = "/login/oauth2";

	private final LoginTickets cookies;
	private final JwtService jwts;
	private final AuthProperties properties;

	public CookieAuthorizationRequestRepository(LoginTickets cookies, JwtService jwts, AuthProperties properties) {
		this.cookies = cookies;
		this.jwts = jwts;
		this.properties = properties;
	}

	@Override
	public void saveAuthorizationRequest(OAuth2AuthorizationRequest saved, HttpServletRequest request,
			HttpServletResponse response) {
		if (saved == null) {
			clear(response);
			return;
		}
		Map<String, Object> claims = new HashMap<>();
		claims.put("authorizationUri", saved.getAuthorizationUri());
		claims.put("requestUri", saved.getAuthorizationRequestUri());
		claims.put("clientId", saved.getClientId());
		claims.put("redirectUri", saved.getRedirectUri());
		claims.put("scopes", String.join(" ", saved.getScopes()));
		claims.put("parameters", saved.getAdditionalParameters());
		claims.put("attributes", saved.getAttributes());
		cookies.write(response, COOKIE, jwts.issue(USE, saved.getState(), claims, properties.loginTtl()), PATH,
				properties.loginTtl());
	}

	@Override
	public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
		return jwts.read(USE, LoginTickets.read(request, COOKIE)).map(CookieAuthorizationRequestRepository::restore)
				.filter(r -> r.getState().equals(request.getParameter("state"))).orElse(null);
	}

	@Override
	public OAuth2AuthorizationRequest removeAuthorizationRequest(HttpServletRequest request,
			HttpServletResponse response) {
		OAuth2AuthorizationRequest loaded = loadAuthorizationRequest(request);
		clear(response);
		return loaded;
	}

	private void clear(HttpServletResponse response) {
		cookies.write(response, COOKIE, "", PATH, Duration.ZERO);
	}

	private static OAuth2AuthorizationRequest restore(Jwt jwt) {
		String scopes = Optional.ofNullable(jwt.getClaimAsString("scopes")).orElse("");
		return OAuth2AuthorizationRequest.authorizationCode().authorizationUri(jwt.getClaimAsString("authorizationUri"))
				.authorizationRequestUri(jwt.getClaimAsString("requestUri")).clientId(jwt.getClaimAsString("clientId"))
				.redirectUri(jwt.getClaimAsString("redirectUri")).state(jwt.getSubject())
				.scopes(scopes.isEmpty() ? Set.of() : Set.of(scopes.split(" ")))
				.additionalParameters(jwt.getClaimAsMap("parameters")).attributes(jwt.getClaimAsMap("attributes"))
				.build();
	}
}
