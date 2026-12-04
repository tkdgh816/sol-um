package io.github.tkdgh816.solum.domain.chillmap;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.github.tkdgh816.solum.domain.chillmap.SegmentGrouper.Mark;
import io.github.tkdgh816.solum.domain.chillmap.SegmentGrouper.Result;
import io.github.tkdgh816.solum.domain.chillmap.SegmentGrouper.Segment;

class SegmentGrouperTest {

	private static final long A = 1, B = 2, C = 3, D = 4;

	private long nextChillId = 1;

	private Mark mark(long memberId, int second) {
		return new Mark(nextChillId++, memberId, second * 1000);
	}

	@Test
	@DisplayName("한 회원이 여러 번 눌러도 혼자서는 구간이 되지 않는다")
	void singleMemberNeverFormsSegment() {
		List<Mark> marks = List.of(mark(A, 10), mark(A, 11), mark(A, 13));

		Result result = SegmentGrouper.group(marks);

		assertThat(result.segments()).isEmpty();
		assertThat(result.rest()).containsExactlyElementsOf(marks);
	}

	@Test
	@DisplayName("같은 회원의 소름은 참여자 한 명으로 센다")
	void countsSameMemberAsOneParticipant() {
		Mark a1 = mark(A, 79), a2 = mark(A, 82), b = mark(B, 83);

		Result result = SegmentGrouper.group(List.of(b, a2, a1));

		assertThat(result.segments()).singleElement().satisfies(segment -> {
			assertThat(segment.participants()).isEqualTo(2);
			assertThat(segment.marks()).containsExactly(a1, a2, b);
		});
		assertThat(result.rest()).isEmpty();
	}

	@Test
	@DisplayName("시작에서 4초 뒤까지는 같은 범위다")
	void windowIncludesFourSecondsAfterStart() {
		Mark a = mark(A, 0), b = mark(B, 4), c = mark(C, 9);

		Result result = SegmentGrouper.group(List.of(a, b, c));

		assertThat(result.segments()).singleElement()
				.satisfies(segment -> assertThat(segment.marks()).containsExactly(a, b));
		assertThat(result.rest()).containsExactly(c);
	}

	@Test
	@DisplayName("앞의 범위보다 참여자가 많은 범위를 먼저 묶는다")
	void groupsDensestWindowFirst() {
		Mark a = mark(A, 0), b = mark(B, 4), c = mark(C, 5), d = mark(D, 8);

		Result result = SegmentGrouper.group(List.of(a, b, c, d));

		assertThat(result.segments()).singleElement().satisfies(segment -> {
			assertThat(segment.participants()).isEqualTo(3);
			assertThat(segment.marks()).containsExactly(b, c, d);
		});
		assertThat(result.rest()).containsExactly(a);
	}

	@Test
	@DisplayName("참여자 수가 같으면 앞의 범위를 묶는다")
	void prefersEarlierWindowOnTie() {
		Mark a = mark(A, 0), b = mark(B, 4), c = mark(C, 8);

		Result result = SegmentGrouper.group(List.of(a, b, c));

		assertThat(result.segments()).singleElement()
				.satisfies(segment -> assertThat(segment.marks()).containsExactly(a, b));
		assertThat(result.rest()).containsExactly(c);
	}

	@Test
	@DisplayName("구간은 재생 시점순으로 돌려준다")
	void returnsSegmentsInPlaybackOrder() {
		Mark a1 = mark(A, 30), b1 = mark(B, 31);
		Mark a2 = mark(A, 60), b2 = mark(B, 61), c2 = mark(C, 62);

		Result result = SegmentGrouper.group(List.of(a2, b2, c2, a1, b1));

		assertThat(result.segments()).extracting(Segment::startMs).containsExactly(30_000, 60_000);
		assertThat(result.segments()).extracting(Segment::participants).containsExactly(2, 3);
	}
}
