package io.github.tkdgh816.solum.dto.response;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import io.github.tkdgh816.solum.domain.chill.MusicElement;
import io.github.tkdgh816.solum.domain.chill.Point;
import io.github.tkdgh816.solum.domain.chill.Sentiment;
import io.github.tkdgh816.solum.domain.chillmap.PointRecord;
import io.github.tkdgh816.solum.domain.chillmap.SegmentGrouper;

public record MapResponse(List<Segment> segments, List<Integer> dotSeconds) {

	private static final int PREVIEW = 3;

	public record PointCount(Sentiment sentiment, MusicElement element, int participants) {
	}

	public record Segment(int startMs, int endMs, int participants, List<PointCount> points,
			List<MapImpressionResponse> preview, int impressionCount) {
	}

	public static MapResponse from(SegmentGrouper.Result grouped, Map<Long, List<PointRecord>> pointsByChill,
			List<MapImpressionResponse> impressions) {
		return new MapResponse(grouped.segments().stream().map(s -> segment(s, pointsByChill, impressions)).toList(),
				grouped.rest().stream().map(m -> m.positionMs() / 1000).distinct().toList());
	}

	private static Segment segment(SegmentGrouper.Segment segment, Map<Long, List<PointRecord>> pointsByChill,
			List<MapImpressionResponse> impressions) {
		Map<Point, Set<Long>> members = new TreeMap<>(
				Comparator.comparing(Point::sentiment).thenComparing(Point::element));
		segment.marks().stream().flatMap(mark -> pointsByChill.get(mark.chillId()).stream())
				.forEach(p -> members.computeIfAbsent(p.point(), k -> new HashSet<>()).add(p.memberId()));
		List<PointCount> counts = members.entrySet().stream()
				.map(e -> new PointCount(e.getKey().sentiment(), e.getKey().element(), e.getValue().size())).toList();
		List<MapImpressionResponse> inside = impressions.stream()
				.filter(i -> i.positionMs() >= segment.startMs() && i.positionMs() <= segment.endMs()).toList();
		return new Segment(segment.startMs(), segment.endMs(), segment.participants(), counts,
				inside.stream().limit(PREVIEW).toList(), inside.size());
	}
}
