package io.github.tkdgh816.solum.domain.chillmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 참여자가 많은 4초 범위부터 소름을 구간으로 묶습니다. */
public final class SegmentGrouper {

	static final int WINDOW_MS = 4_000;
	private static final int MIN_PARTICIPANTS = 2;

	public record Mark(long chillId, long memberId, int positionMs) {
	}

	public record Segment(List<Mark> marks, int participants) {

		public int startMs() {
			return marks.getFirst().positionMs();
		}

		public int endMs() {
			return marks.getLast().positionMs();
		}
	}

	public record Result(List<Segment> segments, List<Mark> rest) {
	}

	private record Window(int from, int to, int participants) {
	}

	private SegmentGrouper() {
	}

	public static Result group(List<Mark> marks) {
		List<Mark> rest = new ArrayList<>(marks);
		rest.sort(Comparator.comparingInt(Mark::positionMs).thenComparingLong(Mark::chillId));
		List<Segment> segments = new ArrayList<>();
		for (Window best = densest(rest); best != null; best = densest(rest)) {
			List<Mark> window = rest.subList(best.from(), best.to());
			segments.add(new Segment(List.copyOf(window), best.participants()));
			window.clear();
		}
		segments.sort(Comparator.comparingInt(Segment::startMs));
		return new Result(List.copyOf(segments), List.copyOf(rest));
	}

	/** 시작 소름을 옮기며 [시작, 시작 + 4초]의 서로 다른 회원 수를 셉니다. 동률이면 앞의 범위가 남습니다. */
	private static Window densest(List<Mark> marks) {
		Window best = null;
		Map<Long, Integer> counts = new HashMap<>();
		int to = 0;
		for (int from = 0; from < marks.size(); from++) {
			long limit = (long) marks.get(from).positionMs() + WINDOW_MS;
			while (to < marks.size() && marks.get(to).positionMs() <= limit) {
				counts.merge(marks.get(to++).memberId(), 1, Integer::sum);
			}
			if (counts.size() >= MIN_PARTICIPANTS && (best == null || counts.size() > best.participants())) {
				best = new Window(from, to, counts.size());
			}
			counts.computeIfPresent(marks.get(from).memberId(), (id, n) -> n == 1 ? null : n - 1);
		}
		return best;
	}
}
