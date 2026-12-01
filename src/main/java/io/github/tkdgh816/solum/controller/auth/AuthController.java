package io.github.tkdgh816.solum.controller.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.github.tkdgh816.solum.dto.request.NicknameRequest;
import io.github.tkdgh816.solum.dto.request.RefreshRequest;
import io.github.tkdgh816.solum.dto.response.LoginResponse;
import io.github.tkdgh816.solum.dto.response.TokenResponse;
import io.github.tkdgh816.solum.security.LoginTickets;
import io.github.tkdgh816.solum.service.auth.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService auth;
	private final LoginTickets tickets;

	public AuthController(AuthService auth, LoginTickets tickets) {
		this.auth = auth;
		this.tickets = tickets;
	}

	/** 외부 로그인으로 받은 티켓을 토큰으로 바꿉니다. 처음 로그인한 계정이면 닉네임이 필요하다고 답합니다. */
	@PostMapping("/login")
	public ResponseEntity<LoginResponse> login(HttpServletRequest request, HttpServletResponse response) {
		return tickets.read(request).map(account -> {
			LoginResponse result = auth.login(account);
			if (!result.nicknameRequired()) {
				tickets.clear(response);
			}
			return ResponseEntity.ok(result);
		}).orElseGet(AuthController::unauthorized);
	}

	/** 닉네임을 정해 로그인을 마칩니다. */
	@PostMapping("/signup")
	public ResponseEntity<TokenResponse> signup(@Valid @RequestBody NicknameRequest body, HttpServletRequest request,
			HttpServletResponse response) {
		return tickets.read(request).map(account -> {
			TokenResponse tokens = auth.signup(account, body.nickname());
			tickets.clear(response);
			return ResponseEntity.ok(tokens);
		}).orElseGet(AuthController::unauthorized);
	}

	/** 닉네임 입력을 중단합니다. */
	@PostMapping("/cancel")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void cancel(HttpServletResponse response) {
		tickets.clear(response);
	}

	@PostMapping("/refresh")
	public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshRequest body) {
		return auth.refresh(body.refreshToken()).map(ResponseEntity::ok).orElseGet(AuthController::unauthorized);
	}

	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void logout(@Valid @RequestBody RefreshRequest body) {
		auth.logout(body.refreshToken());
	}

	private static <T> ResponseEntity<T> unauthorized() {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
	}
}
