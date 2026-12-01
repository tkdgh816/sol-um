package io.github.tkdgh816.solum.service.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.tkdgh816.solum.config.AuthProperties;
import io.github.tkdgh816.solum.domain.auth.RefreshToken;
import io.github.tkdgh816.solum.repository.auth.RefreshTokenRepository;

@Service
public class RefreshTokenService {

	private final RefreshTokenRepository tokens;
	private final AuthProperties properties;
	private final SecureRandom random = new SecureRandom();

	public RefreshTokenService(RefreshTokenRepository tokens, AuthProperties properties) {
		this.tokens = tokens;
		this.properties = properties;
	}

	@Transactional
	public String issue(long memberId) {
		Instant now = Instant.now();
		tokens.deleteExpired(memberId, now);
		byte[] bytes = new byte[32];
		random.nextBytes(bytes);
		String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		tokens.save(new RefreshToken(memberId, hash(token), now.plus(properties.refreshTtl())));
		return token;
	}

	/** 한 번 쓴 토큰은 다시 쓸 수 없습니다. 쓸 수 있는 토큰이면 회원 ID를 돌려줍니다. */
	@Transactional
	public Optional<Long> consume(String token) {
		if (token == null) {
			return Optional.empty();
		}
		String hash = hash(token);
		Optional<RefreshToken> found = tokens.findByTokenHash(hash);
		if (found.isEmpty() || tokens.deleteByHash(hash) == 0) {
			return Optional.empty();
		}
		return found.filter(t -> !t.isExpired(Instant.now())).map(RefreshToken::getMemberId);
	}

	private static String hash(String token) {
		try {
			return HexFormat.of().formatHex(
					MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}
}
