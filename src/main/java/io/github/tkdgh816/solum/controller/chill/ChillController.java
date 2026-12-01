package io.github.tkdgh816.solum.controller.chill;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.github.tkdgh816.solum.domain.auth.MemberPrincipal;
import io.github.tkdgh816.solum.dto.request.AddPointsRequest;
import io.github.tkdgh816.solum.dto.request.AgreeRequest;
import io.github.tkdgh816.solum.dto.request.MarkChillsRequest;
import io.github.tkdgh816.solum.dto.request.ReportRequest;
import io.github.tkdgh816.solum.dto.request.RewriteImpressionRequest;
import io.github.tkdgh816.solum.dto.request.WriteImpressionRequest;
import io.github.tkdgh816.solum.dto.response.AgreementResponse;
import io.github.tkdgh816.solum.dto.response.ChillResponse;
import io.github.tkdgh816.solum.dto.response.MyTrackResponse;
import io.github.tkdgh816.solum.service.chill.ChillService;

@RestController
public class ChillController {

	private final ChillService chills;

	public ChillController(ChillService chills) {
		this.chills = chills;
	}

	@GetMapping("/api/tracks/{trackId}/chills")
	public List<ChillResponse> mine(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long trackId) {
		return chills.mine(me.id(), trackId);
	}

	@PostMapping("/api/tracks/{trackId}/chills")
	public List<ChillResponse> mark(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long trackId,
			@Valid @RequestBody MarkChillsRequest request) {
		return chills.mark(me.id(), trackId, request);
	}

	@DeleteMapping("/api/chills/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id) {
		chills.delete(me.id(), id);
	}

	@PostMapping("/api/chills/{id}/points")
	public ChillResponse addPoints(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id,
			@Valid @RequestBody AddPointsRequest request) {
		return chills.addPoints(me.id(), id, request);
	}

	@DeleteMapping("/api/chills/{id}/points/{pointId}")
	public ChillResponse removePoint(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id,
			@PathVariable long pointId) {
		return chills.removePoint(me.id(), id, pointId);
	}

	@PostMapping("/api/chills/{id}/impressions")
	public ChillResponse write(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id,
			@Valid @RequestBody WriteImpressionRequest request) {
		return chills.write(me.id(), id, request);
	}

	@PatchMapping("/api/impressions/{id}")
	public ChillResponse rewrite(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id,
			@Valid @RequestBody RewriteImpressionRequest request) {
		return chills.rewrite(me.id(), id, request);
	}

	@PutMapping("/api/impressions/{id}/agreement")
	public AgreementResponse agree(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id,
			@Valid @RequestBody AgreeRequest request) {
		return chills.agree(me.id(), id, request);
	}

	@DeleteMapping("/api/impressions/{id}/agreement")
	public AgreementResponse cancelAgreement(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id) {
		return chills.cancelAgreement(me.id(), id);
	}

	@PostMapping("/api/impressions/{id}/reports")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void report(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id,
			@Valid @RequestBody ReportRequest request) {
		chills.report(me.id(), id, request);
	}

	@GetMapping("/api/me/tracks")
	public List<MyTrackResponse> myTracks(@AuthenticationPrincipal MemberPrincipal me) {
		return chills.myTracks(me.id());
	}

	@DeleteMapping("/api/impressions/{id}")
	public ChillResponse deleteImpression(@AuthenticationPrincipal MemberPrincipal me, @PathVariable long id) {
		return chills.deleteImpression(me.id(), id);
	}
}
