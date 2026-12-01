package io.github.tkdgh816.solum.dto.response;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.tkdgh816.solum.domain.chill.Point;
import io.github.tkdgh816.solum.domain.chillmap.ImpressionRecord;

/** agreed는 보는 회원이 이 감상에 공감했는지, mine은 보는 회원이 쓴 감상인지입니다. */
public record MapImpressionResponse(long id, int positionMs, String nickname, String body, int version,
		List<Point> points, long agreements, boolean agreed, boolean mine) {

	/** 재생 시점, 작성 순으로 받은 기록을 공감 수가 많은 순으로 다시 정렬합니다. 공감 수가 같으면 받은 순서를 유지합니다. */
	public static List<MapImpressionResponse> from(List<ImpressionRecord> records, Map<Long, Long> agreements,
			Set<Long> agreedIds, Long viewerId) {
		Map<Long, MapImpressionResponse> results = new LinkedHashMap<>();
		for (ImpressionRecord r : records) {
			results.computeIfAbsent(r.id(),
					id -> new MapImpressionResponse(id, r.positionMs(), r.nickname(), r.body(), r.bodyVersion(),
							new ArrayList<>(), agreements.getOrDefault(id, 0L), agreedIds.contains(id),
							viewerId != null && viewerId == r.memberId()))
					.points().add(r.point());
		}
		return results.values().stream()
				.sorted(Comparator.comparingLong(MapImpressionResponse::agreements).reversed()).toList();
	}
}
