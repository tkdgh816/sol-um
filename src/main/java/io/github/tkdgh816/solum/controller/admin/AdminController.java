package io.github.tkdgh816.solum.controller.admin;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.github.tkdgh816.solum.domain.auth.MemberPrincipal;
import io.github.tkdgh816.solum.dto.response.MemberResponse;
import io.github.tkdgh816.solum.dto.response.ReviewResponse;
import io.github.tkdgh816.solum.service.admin.AdminService;

/** 운영자만 쓸 수 있습니다. 운영자가 아니면 404로 답합니다. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

	private final AdminService admin;

	public AdminController(AdminService admin) {
		this.admin = admin;
	}

	@GetMapping("/reviews")
	public List<ReviewResponse> reviews(@AuthenticationPrincipal MemberPrincipal me) {
		return admin.reviews(me.id());
	}

	@PostMapping("/impressions/{id}/hide")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void hide(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id) {
		admin.hide(me.id(), id);
	}

	@PostMapping("/impressions/{id}/keep")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void keep(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id) {
		admin.keep(me.id(), id);
	}

	@PostMapping("/impressions/{id}/unhide")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void unhide(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id) {
		admin.unhide(me.id(), id);
	}

	@PostMapping("/members/{id}/nickname-reset")
	public MemberResponse resetNickname(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id) {
		return admin.resetNickname(me.id(), id);
	}
}
