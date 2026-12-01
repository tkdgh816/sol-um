package io.github.tkdgh816.solum.repository.auth;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import io.github.tkdgh816.solum.domain.auth.RefreshToken;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

	Optional<RefreshToken> findByTokenHash(String tokenHash);

	/** 지운 건수로, 같은 토큰을 동시에 쓴 요청 가운데 하나만 성공하게 합니다. */
	@Modifying
	@Query("delete from RefreshToken t where t.tokenHash = :tokenHash")
	int deleteByHash(String tokenHash);

	@Modifying
	@Query("delete from RefreshToken t where t.memberId = :memberId")
	int deleteByMember(long memberId);

	@Modifying
	@Query("delete from RefreshToken t where t.memberId = :memberId and t.expiresAt <= :now")
	int deleteExpired(long memberId, Instant now);
}
