package io.github.tkdgh816.solum.service.admin;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import io.github.tkdgh816.solum.config.AdminProperties;
import io.github.tkdgh816.solum.domain.chill.Chill;
import io.github.tkdgh816.solum.domain.chill.Impression;
import io.github.tkdgh816.solum.domain.common.NotFoundException;
import io.github.tkdgh816.solum.domain.member.Member;
import io.github.tkdgh816.solum.dto.response.MemberResponse;
import io.github.tkdgh816.solum.dto.response.ReviewResponse;
import io.github.tkdgh816.solum.repository.chill.ChillRepository;
import io.github.tkdgh816.solum.repository.chill.ImpressionRepository;
import io.github.tkdgh816.solum.repository.member.MemberRepository;
import io.github.tkdgh816.solum.service.member.MemberService;

/** 운영자가 아닌 회원에게는 없는 기능처럼 답합니다. */
@Service
public class AdminService {

	private final AdminProperties properties;
	private final ImpressionRepository impressions;
	private final ChillRepository chills;
	private final MemberRepository memberRepository;
	private final MemberService members;

	public AdminService(AdminProperties properties, ImpressionRepository impressions, ChillRepository chills,
			MemberRepository memberRepository, MemberService members) {
		this.properties = properties;
		this.impressions = impressions;
		this.chills = chills;
		this.memberRepository = memberRepository;
		this.members = members;
	}

	public boolean isAdmin(long memberId) {
		return properties.memberIds().contains(memberId);
	}

	/** 검토하지 않은 신고가 있거나 숨긴 감상입니다. */
	@Transactional(readOnly = true)
	public List<ReviewResponse> reviews(long adminId) {
		requireAdmin(adminId);
		List<Impression> found = impressions.findForReview();
		Map<Long, String> nicknames = memberRepository
				.findAllById(found.stream().map(i -> i.getChill().getMemberId()).distinct().toList()).stream()
				.collect(Collectors.toMap(Member::getId, Member::getNickname));
		return found.stream().map(i -> {
			Chill chill = i.getChill();
			return new ReviewResponse(i.getId(), chill.getAlbumTrackId(), chill.getPositionMs(), chill.getMemberId(),
					nicknames.get(chill.getMemberId()), i.getBody(), i.isHidden(), i.openReports());
		}).toList();
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void hide(long adminId, long impressionId) {
		review(adminId, impressionId, Impression::hide);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void keep(long adminId, long impressionId) {
		review(adminId, impressionId, Impression::keep);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void unhide(long adminId, long impressionId) {
		review(adminId, impressionId, Impression::unhide);
	}

	public MemberResponse resetNickname(long adminId, long memberId) {
		requireAdmin(adminId);
		return members.resetNickname(memberId);
	}

	/**
	 * 감상 수정·공감과 같은 소름 잠금을 얻은 뒤에 감상을 읽습니다. 잠금 없이 읽으면 그사이 커밋된 수정을 이전 본문으로
	 * 덮어쓰거나, 수정이 숨김을 되돌릴 수 있습니다.
	 */
	private void review(long adminId, long impressionId, Consumer<Impression> decision) {
		requireAdmin(adminId);
		long chillId = impressions.findChillIdById(impressionId).orElseThrow(NotFoundException::new);
		Chill chill = chills.findForUpdate(chillId).orElseThrow(NotFoundException::new);
		decision.accept(chill.getImpressions().stream().filter(i -> i.getId() == impressionId).findFirst()
				.orElseThrow(NotFoundException::new));
	}

	private void requireAdmin(long memberId) {
		if (!isAdmin(memberId)) {
			throw new NotFoundException();
		}
	}
}
