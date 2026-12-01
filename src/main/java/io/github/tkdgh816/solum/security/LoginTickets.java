package io.github.tkdgh816.solum.security;

import java.time.Duration;
import java.util.Optional;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import io.github.tkdgh816.solum.config.AuthProperties;
import io.github.tkdgh816.solum.domain.member.LoginAccount;
import io.github.tkdgh816.solum.service.auth.JwtService;

/**
 * 외부 로그인은 브라우저 이동으로 끝나므로 토큰을 응답 본문으로 바로 줄 수 없습니다. 확인한 계정을 스크립트가 읽을 수 없는 단기
 * 쿠키(티켓)에 담아 두고, 화면이 /api/auth에서 토큰으로 바꿉니다. 토큰을 주소에 싣지 않기 위한 방법입니다.
 */
@Component
public class LoginTickets {

	public static final String DONE_PAGE = "/login/done";
	private static final String TICKET = "SOLUM_TICKET";
	private static final String TICKET_PATH = "/api/auth";

	private final JwtService jwts;
	private final AuthProperties properties;

	public LoginTickets(JwtService jwts, AuthProperties properties) {
		this.jwts = jwts;
		this.properties = properties;
	}

	public void issue(LoginAccount account, HttpServletResponse response) {
		write(response, TICKET, jwts.issueTicket(account), TICKET_PATH, properties.loginTtl());
	}

	public Optional<LoginAccount> read(HttpServletRequest request) {
		return jwts.readTicket(read(request, TICKET));
	}

	public void clear(HttpServletResponse response) {
		write(response, TICKET, "", TICKET_PATH, Duration.ZERO);
	}

	static String read(HttpServletRequest request, String name) {
		Cookie cookie = WebUtils.getCookie(request, name);
		return cookie == null ? null : cookie.getValue();
	}

	void write(HttpServletResponse response, String name, String value, String path, Duration age) {
		response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(name, value).path(path).maxAge(age)
				.httpOnly(true).secure(properties.secureCookies()).sameSite("Lax").build().toString());
	}
}
