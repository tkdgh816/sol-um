package io.github.tkdgh816.solum.security;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import io.github.tkdgh816.solum.service.auth.AuthService;

@Configuration
public class SecurityConfig {

	/** 토큰을 스크립트가 다루므로, 이 서비스와 YouTube 플레이어 외의 스크립트는 실행하지 않게 합니다. */
	private static final String CONTENT_SECURITY_POLICY = String.join("; ", "default-src 'self'",
			"script-src 'self' https://www.youtube.com", "frame-src https://www.youtube.com",
			"img-src 'self' data: https://i.ytimg.com", "style-src 'self' 'unsafe-inline'", "object-src 'none'",
			"base-uri 'self'", "form-action 'self'", "frame-ancestors 'none'");

	@Bean
	SecurityFilterChain security(HttpSecurity http, AuthService auth, LoginTickets tickets,
			CookieAuthorizationRequestRepository authorizationRequests,
			ObjectProvider<ClientRegistrationRepository> registrations) throws Exception {
		http.authorizeHttpRequests(authorize -> authorize
				.requestMatchers("/api/auth/**").permitAll()
				.requestMatchers(HttpMethod.GET, "/api/tracks/*/chills", "/api/tracks/*/recommendations",
						"/api/me/*", "/api/admin/**").authenticated()
				.requestMatchers(HttpMethod.GET, "/api/**").permitAll()
				.requestMatchers("/api/**").authenticated()
				.anyRequest().permitAll());
		http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
		http.requestCache(cache -> cache.disable());
		// 회원의 요청은 브라우저가 자동으로 붙이지 않는 Authorization 헤더로만 확인하므로 CSRF 토큰을 쓰지 않습니다.
		// 로그인 티켓 쿠키는 SameSite=Lax라 다른 사이트의 POST에는 실리지 않습니다.
		http.csrf(csrf -> csrf.disable());
		http.logout(logout -> logout.disable());
		http.headers(headers -> headers.contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY)));
		http.exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
		http.addFilterBefore(new JwtAuthenticationFilter(auth), UsernamePasswordAuthenticationFilter.class);
		if (registrations.getIfAvailable() != null) {
			http.oauth2Login(oauth -> oauth.loginPage("/login")
					.authorizationEndpoint(e -> e.authorizationRequestRepository(authorizationRequests))
					.authorizedClientRepository(new NoAuthorizedClientRepository())
					.successHandler((request, response, authentication) -> {
						tickets.issue(OAuthAccounts.from((OAuth2AuthenticationToken) authentication), response);
						response.sendRedirect(LoginTickets.DONE_PAGE);
					}).failureUrl("/login?failed"));
		}
		return http.build();
	}
}
