package io.github.tkdgh816.solum.domain.chill;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 최근 감상부터 차례로 받아 첫 화면의 수록곡을 고릅니다. 한 회원의 감상으로는 정해진 곡 수까지만 오릅니다. */
public final class RecentTrackPicker {

	private final int max;
	private final int perMember;
	private final Set<Long> tracks = new LinkedHashSet<>();
	private final Map<Long, Integer> countByMember = new HashMap<>();

	public RecentTrackPicker(int max, int perMember) {
		this.max = max;
		this.perMember = perMember;
	}

	public void offer(RecentImpression impression) {
		if (isFull() || tracks.contains(impression.trackId())
				|| countByMember.getOrDefault(impression.memberId(), 0) >= perMember) {
			return;
		}
		tracks.add(impression.trackId());
		countByMember.merge(impression.memberId(), 1, Integer::sum);
	}

	public boolean isFull() {
		return tracks.size() >= max;
	}

	public List<Long> tracks() {
		return List.copyOf(tracks);
	}
}
