package io.github.tkdgh816.solum.controller.member;

import java.util.Map;
import java.util.Optional;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.github.tkdgh816.solum.domain.auth.MemberPrincipal;
import io.github.tkdgh816.solum.dto.request.NicknameRequest;
import io.github.tkdgh816.solum.dto.response.MemberResponse;
import io.github.tkdgh816.solum.service.member.MemberService;
import io.github.tkdgh816.solum.service.member.WithdrawalService;

@RestController
public class MemberController {

	private final MemberService members;
	private final WithdrawalService withdrawals;

	public MemberController(MemberService members, WithdrawalService withdrawals) {
		this.members = members;
		this.withdrawals = withdrawals;
	}

	/** 로그인하지 않았으면 빈 객체입니다. */
	@GetMapping("/api/me")
	public Object me(@AuthenticationPrincipal MemberPrincipal me) {
		return Optional.ofNullable(me).flatMap(m -> members.me(m.id())).<Object>map(m -> m).orElse(Map.of());
	}

	/** 탈퇴합니다. 되돌릴 수 없습니다. */
	@DeleteMapping("/api/me")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void withdraw(@AuthenticationPrincipal MemberPrincipal me) {
		withdrawals.withdraw(me.id());
	}

	@PatchMapping("/api/me")
	public MemberResponse rename(@AuthenticationPrincipal MemberPrincipal me,
			@Valid @RequestBody NicknameRequest request) {
		return members.rename(me.id(), request.nickname());
	}
}
