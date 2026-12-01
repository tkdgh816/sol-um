package io.github.tkdgh816.solum.service.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

import io.github.tkdgh816.solum.config.AuthProperties;
import io.github.tkdgh816.solum.config.JwtConfig;
import io.github.tkdgh816.solum.domain.auth.MemberPrincipal;
import io.github.tkdgh816.solum.domain.member.LoginAccount;

/** 용도(use)가 다른 토큰은 서로 바꿔 쓸 수 없습니다. */
@Service
public class JwtService {

	private static final String USE = "use";
	private static final String ACCESS = "access";
	private static final String TICKET = "ticket";
	private static final String PROVIDER = "provider";

	private final JwtEncoder encoder;
	private final JwtDecoder decoder;
	private final AuthProperties properties;

	public JwtService(JwtEncoder encoder, JwtDecoder decoder, AuthProperties properties) {
		this.encoder = encoder;
		this.decoder = decoder;
		this.properties = properties;
	}

	public String issueAccess(long memberId) {
		return issue(ACCESS, Long.toString(memberId), Map.of(), properties.accessTtl());
	}

	public Optional<MemberPrincipal> readAccess(String token) {
		return read(ACCESS, token).map(jwt -> new MemberPrincipal(Long.parseLong(jwt.getSubject())));
	}

	/** 외부 로그인으로 확인한 계정입니다. 화면이 이 티켓을 토큰으로 바꿉니다. */
	public String issueTicket(LoginAccount account) {
		return issue(TICKET, account.userId(), Map.of(PROVIDER, account.provider()), properties.loginTtl());
	}

	public Optional<LoginAccount> readTicket(String token) {
		return read(TICKET, token).map(jwt -> new LoginAccount(jwt.getClaimAsString(PROVIDER), jwt.getSubject()));
	}

	public String issue(String use, String subject, Map<String, Object> claims, Duration ttl) {
		Instant now = Instant.now();
		JwtClaimsSet set = JwtClaimsSet.builder().issuer(JwtConfig.ISSUER).subject(subject).issuedAt(now)
				.expiresAt(now.plus(ttl)).claim(USE, use).claims(all -> all.putAll(claims)).build();
		return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), set))
				.getTokenValue();
	}

	public Optional<Jwt> read(String use, String token) {
		if (token == null || token.isEmpty()) {
			return Optional.empty();
		}
		try {
			return Optional.of(decoder.decode(token)).filter(jwt -> use.equals(jwt.getClaimAsString(USE)));
		} catch (JwtException e) {
			return Optional.empty();
		}
	}
}
