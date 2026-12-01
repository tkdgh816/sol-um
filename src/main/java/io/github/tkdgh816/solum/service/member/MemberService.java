package io.github.tkdgh816.solum.service.member;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import io.github.tkdgh816.solum.config.AdminProperties;
import io.github.tkdgh816.solum.domain.common.NotFoundException;
import io.github.tkdgh816.solum.domain.member.LoginAccount;
import io.github.tkdgh816.solum.domain.member.Member;
import io.github.tkdgh816.solum.domain.member.Nickname;
import io.github.tkdgh816.solum.domain.member.NicknameException;
import io.github.tkdgh816.solum.dto.response.MemberResponse;
import io.github.tkdgh816.solum.repository.member.MemberRepository;

@Service
public class MemberService {

	private static final String DUPLICATE = "다른 회원이 쓰는 닉네임이에요.";

	private final MemberRepository members;
	private final AdminProperties admins;
	private final SecureRandom random = new SecureRandom();

	public MemberService(MemberRepository members, AdminProperties admins) {
		this.members = members;
		this.admins = admins;
	}

	public Optional<MemberResponse> me(long id) {
		return members.findById(id).map(this::response);
	}

	public boolean exists(long id) {
		return members.existsById(id);
	}

	public Optional<Member> find(LoginAccount account) {
		return members.findByProviderAndProviderUserId(account.provider(), account.userId());
	}

	/** 같은 계정으로 동시에 가입을 마치면 먼저 만들어진 회원을 사용합니다. */
	public Member join(LoginAccount account, String nickname) {
		Nickname valid = new Nickname(nickname);
		return find(account).orElseGet(() -> {
			try {
				return members.saveAndFlush(new Member(account, valid, Instant.now()));
			} catch (DataIntegrityViolationException e) {
				return find(account).orElseThrow(() -> new NicknameException(DUPLICATE));
			}
		});
	}

	public MemberResponse rename(long id, String nickname) {
		Nickname valid = new Nickname(nickname);
		Member member = members.findById(id).orElseThrow(NotFoundException::new);
		if (members.existsByNicknameKeyAndIdNot(valid.key(), id)) {
			throw new NicknameException(DUPLICATE);
		}
		member.rename(valid);
		try {
			return response(members.saveAndFlush(member));
		} catch (DataIntegrityViolationException e) {
			throw new NicknameException(DUPLICATE);
		}
	}

	/** 부적절한 닉네임을 임의의 이름으로 바꿉니다. 회원은 그 뒤 닉네임을 다시 정할 수 있습니다. */
	public MemberResponse resetNickname(long id) {
		Member member = members.findById(id).orElseThrow(NotFoundException::new);
		for (int attempt = 0; attempt < 5; attempt++) {
			Nickname generated = new Nickname("회원" + (100_000_000 + random.nextInt(900_000_000)));
			if (members.existsByNicknameKeyAndIdNot(generated.key(), id)) {
				continue;
			}
			member.rename(generated);
			try {
				return response(members.saveAndFlush(member));
			} catch (DataIntegrityViolationException e) {
				// 그사이 다른 회원이 같은 이름을 정했습니다. 다른 이름으로 다시 시도합니다.
			}
		}
		throw new IllegalStateException("닉네임을 초기화하지 못했습니다.");
	}

	private MemberResponse response(Member member) {
		return new MemberResponse(member.getId(), member.getNickname(), admins.memberIds().contains(member.getId()));
	}
}
