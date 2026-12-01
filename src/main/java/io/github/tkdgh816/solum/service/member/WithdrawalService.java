package io.github.tkdgh816.solum.service.member;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.tkdgh816.solum.repository.auth.RefreshTokenRepository;
import io.github.tkdgh816.solum.repository.chill.ChillRepository;
import io.github.tkdgh816.solum.repository.chill.ImpressionRepository;
import io.github.tkdgh816.solum.repository.member.MemberRepository;

@Service
public class WithdrawalService {

	private final MemberRepository members;
	private final ChillRepository chills;
	private final ImpressionRepository impressions;
	private final RefreshTokenRepository refreshTokens;

	public WithdrawalService(MemberRepository members, ChillRepository chills, ImpressionRepository impressions,
			RefreshTokenRepository refreshTokens) {
		this.members = members;
		this.chills = chills;
		this.impressions = impressions;
		this.refreshTokens = refreshTokens;
	}

	/**
	 * 회원의 소름·포인트·감상과 그 감상이 받은 공감·신고, 회원이 남의 감상에 한 공감과 신고를 모두 삭제합니다. 같은 계정으로 다시
	 * 로그인하면 새 회원이 됩니다.
	 */
	@Transactional
	public void withdraw(long memberId) {
		impressions.deleteAgreementsByMember(memberId);
		impressions.deleteReportsByMember(memberId);
		chills.deleteAll(chills.findByMemberId(memberId));
		chills.flush();
		refreshTokens.deleteByMember(memberId);
		members.deleteById(memberId);
	}
}
