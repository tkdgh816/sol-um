package io.github.tkdgh816.solum.domain.member;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "members")
public class Member {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private String provider;
	private String providerUserId;
	private String nickname;
	private String nicknameKey;
	private Instant createdAt;

	protected Member() {
	}

	public Member(LoginAccount account, Nickname nickname, Instant createdAt) {
		this.provider = account.provider();
		this.providerUserId = account.userId();
		this.createdAt = createdAt;
		rename(nickname);
	}

	public void rename(Nickname nickname) {
		this.nickname = nickname.value();
		this.nicknameKey = nickname.key();
	}

	public Long getId() {
		return id;
	}

	public String getNickname() {
		return nickname;
	}
}
