package io.github.tkdgh816.solum.service.auth;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.tkdgh816.solum.domain.auth.MemberPrincipal;
import io.github.tkdgh816.solum.domain.member.LoginAccount;
import io.github.tkdgh816.solum.dto.response.LoginResponse;
import io.github.tkdgh816.solum.dto.response.TokenResponse;
import io.github.tkdgh816.solum.service.member.MemberService;

@Service
public class AuthService {

	private final MemberService members;
	private final JwtService jwts;
	private final RefreshTokenService refreshTokens;

	public AuthService(MemberService members, JwtService jwts, RefreshTokenService refreshTokens) {
		this.members = members;
		this.jwts = jwts;
		this.refreshTokens = refreshTokens;
	}

	/** 이미 회원인 계정이면 토큰을 주고, 처음이면 닉네임을 요구합니다. */
	public LoginResponse login(LoginAccount account) {
		return members.find(account).map(member -> LoginResponse.completed(issue(member.getId())))
				.orElseGet(LoginResponse::requiresNickname);
	}

	public TokenResponse signup(LoginAccount account, String nickname) {
		return issue(members.join(account, nickname).getId());
	}

	/** 갱신 토큰은 한 번 쓰면 새것으로 바뀝니다. 쓸 수 없는 토큰이면 비어 있습니다. */
	@Transactional
	public Optional<TokenResponse> refresh(String refreshToken) {
		return refreshTokens.consume(refreshToken).map(this::issue);
	}

	public void logout(String refreshToken) {
		refreshTokens.consume(refreshToken);
	}

	/** 탈퇴한 회원의 토큰은 만료 전이라도 받지 않습니다. */
	public Optional<MemberPrincipal> authenticate(String accessToken) {
		return jwts.readAccess(accessToken).filter(principal -> members.exists(principal.id()));
	}

	private TokenResponse issue(long memberId) {
		return new TokenResponse(jwts.issueAccess(memberId), refreshTokens.issue(memberId));
	}
}
