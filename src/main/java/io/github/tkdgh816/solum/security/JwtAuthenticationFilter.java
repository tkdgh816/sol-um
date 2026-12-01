package io.github.tkdgh816.solum.security;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import io.github.tkdgh816.solum.domain.auth.MemberPrincipal;
import io.github.tkdgh816.solum.service.auth.AuthService;

/**
 * Authorization: Bearer 헤더의 접근 토큰으로 회원을 확인합니다. 헤더가 없으면 로그인하지 않은 요청이고, 토큰이 틀렸거나
 * 만료되었으면 화면이 토큰을 갱신하도록 401로 답합니다.
 */
class JwtAuthenticationFilter extends OncePerRequestFilter {

	private static final String BEARER = "Bearer ";

	private final AuthService auth;

	JwtAuthenticationFilter(AuthService auth) {
		this.auth = auth;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String header = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (header != null && header.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
			Optional<MemberPrincipal> principal = auth.authenticate(header.substring(BEARER.length()).strip());
			if (principal.isEmpty()) {
				response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"invalid_token\"");
				response.setStatus(HttpStatus.UNAUTHORIZED.value());
				return;
			}
			SecurityContext context = SecurityContextHolder.createEmptyContext();
			context.setAuthentication(
					UsernamePasswordAuthenticationToken.authenticated(principal.get(), null, List.of()));
			SecurityContextHolder.setContext(context);
		}
		chain.doFilter(request, response);
	}
}
