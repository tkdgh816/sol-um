package io.github.tkdgh816.solum.domain.auth;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 갱신 토큰의 원문은 저장하지 않고 해시만 저장합니다. */
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private long memberId;
	private String tokenHash;
	private Instant expiresAt;

	protected RefreshToken() {
	}

	public RefreshToken(long memberId, String tokenHash, Instant expiresAt) {
		this.memberId = memberId;
		this.tokenHash = tokenHash;
		this.expiresAt = expiresAt;
	}

	public boolean isExpired(Instant now) {
		return !expiresAt.isAfter(now);
	}

	public long getMemberId() {
		return memberId;
	}
}
