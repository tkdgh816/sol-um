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

	/** 공감순으로 줄 세운 감상의 시점입니다. 본문은 미리보기로 고른 감상만 따로 읽습니다. */
	public record Ranked(long id, int positionMs) {
	}

	/** 구간마다 미리보기로 보여 줄 감상입니다. {@link #from}이 같은 규칙으로 고릅니다. */
	public static Set<Long> previewIds(SegmentGrouper.Result grouped, List<Ranked> ranked) {
		Set<Long> ids = new HashSet<>();
		grouped.segments().forEach(s -> inside(s, ranked).stream().limit(PREVIEW).map(Ranked::id).forEach(ids::add));
		return ids;
	}

	public static MapResponse from(SegmentGrouper.Result grouped, Map<Long, List<PointRecord>> pointsByChill,
			List<Ranked> ranked, Map<Long, MapImpressionResponse> previews) {
		return new MapResponse(
				grouped.segments().stream().map(s -> segment(s, pointsByChill, ranked, previews)).toList(),
				grouped.rest().stream().map(m -> m.positionMs() / 1000).distinct().toList());
	}

	private static List<Ranked> inside(SegmentGrouper.Segment segment, List<Ranked> ranked) {
		return ranked.stream().filter(i -> i.positionMs() >= segment.startMs() && i.positionMs() <= segment.endMs())
				.toList();
	}

	private static Segment segment(SegmentGrouper.Segment segment, Map<Long, List<PointRecord>> pointsByChill,
			List<Ranked> ranked, Map<Long, MapImpressionResponse> previews) {
		Map<Point, Set<Long>> members = new TreeMap<>(
				Comparator.comparing(Point::sentiment).thenComparing(Point::element));
		segment.marks().stream().flatMap(mark -> pointsByChill.get(mark.chillId()).stream())
				.forEach(p -> members.computeIfAbsent(p.point(), k -> new HashSet<>()).add(p.memberId()));
		List<PointCount> counts = members.entrySet().stream()
				.map(e -> new PointCount(e.getKey().sentiment(), e.getKey().element(), e.getValue().size())).toList();
		List<Ranked> inside = inside(segment, ranked);
		return new Segment(segment.startMs(), segment.endMs(), segment.participants(), counts,
				inside.stream().limit(PREVIEW).map(i -> previews.get(i.id())).toList(), inside.size());
	}
}
