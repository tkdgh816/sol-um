package io.github.tkdgh816.solum.controller.chillmap;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.tkdgh816.solum.domain.auth.MemberPrincipal;
import io.github.tkdgh816.solum.domain.chill.MusicElement;
import io.github.tkdgh816.solum.domain.chill.Sentiment;
import io.github.tkdgh816.solum.domain.chillmap.MapFilter;
import io.github.tkdgh816.solum.dto.response.MapImpressionResponse;
import io.github.tkdgh816.solum.dto.response.MapResponse;
import io.github.tkdgh816.solum.dto.response.RecommendationResponse;
import io.github.tkdgh816.solum.dto.response.SharedChillResponse;
import io.github.tkdgh816.solum.service.chillmap.ChillMapService;

/** 추천을 빼고는 로그인하지 않아도 볼 수 있습니다. 로그인했다면 내가 공감한 감상을 함께 알려 줍니다. */
@RestController
public class ChillMapController {

	private final ChillMapService maps;

	public ChillMapController(ChillMapService maps) {
		this.maps = maps;
	}

	@GetMapping("/api/tracks/{trackId}/map")
	public MapResponse map(@PathVariable long trackId, @RequestParam(required = false) Sentiment sentiment,
			@RequestParam(required = false) MusicElement element, @AuthenticationPrincipal MemberPrincipal me) {
		return maps.map(trackId, new MapFilter(sentiment, element), viewer(me));
	}

	@GetMapping("/api/tracks/{trackId}/impressions")
	public List<MapImpressionResponse> impressions(@PathVariable long trackId, @RequestParam int fromMs,
			@RequestParam int toMs, @RequestParam(required = false) Sentiment sentiment,
			@RequestParam(required = false) MusicElement element, @AuthenticationPrincipal MemberPrincipal me) {
		return maps.impressions(trackId, new MapFilter(sentiment, element), fromMs, toMs, viewer(me));
	}

	@GetMapping("/api/tracks/{trackId}/shared-chills/{key}")
	public SharedChillResponse shared(@PathVariable long trackId,
			@PathVariable String key, @AuthenticationPrincipal MemberPrincipal me) {
		return maps.shared(trackId, key, viewer(me));
	}

	/** startMs는 구간을 골랐을 때의 대표 시점입니다. */
	@GetMapping("/api/tracks/{trackId}/recommendations")
	public RecommendationResponse recommendations(@PathVariable long trackId, @RequestParam int startMs,
			@RequestParam(required = false) Sentiment sentiment, @RequestParam(required = false) MusicElement element,
			@AuthenticationPrincipal MemberPrincipal me) {
		return maps.recommendations(trackId, new MapFilter(sentiment, element), startMs, me.id());
	}

	private static Long viewer(MemberPrincipal me) {
		return me == null ? null : me.id();
	}
}
