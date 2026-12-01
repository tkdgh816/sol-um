package io.github.tkdgh816.solum.repository.member;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import io.github.tkdgh816.solum.domain.member.Member;

public interface MemberRepository extends JpaRepository<Member, Long> {

	Optional<Member> findByProviderAndProviderUserId(String provider, String providerUserId);

	boolean existsByNicknameKeyAndIdNot(String nicknameKey, long id);
}
