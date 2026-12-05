package io.github.tkdgh816.solum.bench;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.MountableFile;

import io.github.tkdgh816.solum.domain.chill.MusicElement;
import io.github.tkdgh816.solum.domain.chill.Sentiment;
import io.github.tkdgh816.solum.domain.chillmap.MapFilter;
import io.github.tkdgh816.solum.domain.chillmap.PointRecord;
import io.github.tkdgh816.solum.domain.chillmap.SegmentGrouper;
import io.github.tkdgh816.solum.domain.chillmap.SegmentGrouper.Mark;
import io.github.tkdgh816.solum.dto.response.MapResponse;
import io.github.tkdgh816.solum.repository.chill.ChillPointRepository;
import io.github.tkdgh816.solum.repository.chill.ImpressionRepository;
import io.github.tkdgh816.solum.service.chillmap.ChillMapService;

/**
 * 소름 지도({@link ChillMapService#map}) 한 번의 응답 시간을 소름 수별로 잽니다. 지도는 요청마다 그 수록곡의 기록 전체를 읽어 다시
 * 계산하므로, 소름이 많은 곡에서 얼마나 느려지는지와 어느 단계가 시간을 쓰는지를 봅니다.
 *
 * <p>
 * 곡마다 소름의 1/3에 감상(200자)이 있고, 감상마다 공감이 0~4개 있습니다. 소름은 여섯 대목에 몰리게 만들어 실제 곡처럼 구간이
 * 생깁니다. 데이터는 SQL로 만들므로 매번 같습니다.
 *
 * <p>
 * {@code ./gradlew bench --tests "*ChillMapBench" -Pbench.label=<이름>}으로 실행하면
 * db/bench/results/map-&lt;이름&gt;.md에 결과를 씁니다.
 */
@Tag("bench")
@Testcontainers
@SpringBootTest(properties = "solum.auth.jwt-secret=test-only-secret-test-only-secret-0123456789")
class ChillMapBench {

	@Container
	@ServiceConnection
	static MySQLContainer mysql = new MySQLContainer("mysql:8.4")
			.withCopyFileToContainer(MountableFile.forHostPath("db/schema.sql"),
					"/docker-entrypoint-initdb.d/schema.sql");

	/** 수록곡 ID와 그 곡의 소름 수입니다. */
	private static final Map<Long, Integer> SIZES = Map.of(1L, 1_000, 2L, 10_000, 3L, 30_000);
	private static final List<Long> TRACKS = List.of(1L, 2L, 3L);
	private static final int MEMBERS = 10_000;
	private static final MapFilter ALL = new MapFilter(null, null);
	private static final MapFilter ONE_POINT = new MapFilter(Sentiment.POSITIVE, MusicElement.MELODY);
	private static final int WARMUP = 2;
	private static final int REPS = 10;

	@Autowired
	ChillMapService maps;
	@Autowired
	ChillPointRepository points;
	@Autowired
	ImpressionRepository impressions;
	@Autowired
	JdbcTemplate jdbc;

	private record Row(long trackId, String what, double medianMs, String size, String digest) {
	}

	@Test
	void measure() throws Exception {
		String label = System.getProperty("bench.label", "local");
		seed();

		List<Row> rows = new ArrayList<>();
		for (long track : TRACKS) {
			rows.add(time(track, "지도 · 전체", () -> {
				MapResponse map = maps.map(track, ALL, null);
				return new Measured(map.segments().size() + "구간", map.toString());
			}));
			rows.add(time(track, "지도 · 좋음+멜로디", () -> {
				MapResponse map = maps.map(track, ONE_POINT, null);
				return new Measured(map.segments().size() + "구간", map.toString());
			}));
			List<PointRecord> records = points.findRecordsByTrack(track);
			rows.add(time(track, "└ 포인트 조회", () -> {
				List<PointRecord> found = points.findRecordsByTrack(track);
				return new Measured(found.size() + "행", null);
			}));
			List<Mark> marks = marks(records);
			rows.add(time(track, "└ 구간 묶기", () -> {
				var grouped = SegmentGrouper.group(marks);
				return new Measured(marks.size() + "소름", null);
			}));
			rows.add(time(track, "└ 감상 시점 조회", () -> {
				var found = impressions.findPointRecords(track);
				return new Measured(found.size() + "행", null);
			}));
			rows.add(time(track, "└ 감상 전체 조회", () -> {
				var found = impressions.findRecords(track, 0, Integer.MAX_VALUE);
				return new Measured(found.size() + "행", null);
			}));
			rows.add(time(track, "└ 공감 수", () -> {
				var found = impressions.countAgreements(track);
				return new Measured(found.size() + "행", null);
			}));
		}

		Path out = Path.of("db/bench/results", "map-" + label + ".md");
		Files.createDirectories(out.getParent());
		Files.writeString(out, report(label, rows));
		assertThat(out).exists();
	}

	private record Measured(String size, String text) {
	}

	/** 서비스와 같은 방식으로 소름마다 첫 포인트의 기록을 표시로 씁니다(필터 ‘전체’). */
	private static List<Mark> marks(List<PointRecord> records) {
		return records.stream().collect(Collectors.groupingBy(PointRecord::chillId)).values().stream()
				.map(List::getFirst).map(p -> new Mark(p.chillId(), p.memberId(), p.positionMs())).toList();
	}

	private void seed() {
		jdbc.execute("CREATE TABLE digits (d INT NOT NULL)");
		jdbc.execute("INSERT INTO digits VALUES (0),(1),(2),(3),(4),(5),(6),(7),(8),(9)");
		jdbc.execute("CREATE TABLE nums (n INT NOT NULL PRIMARY KEY)");
		jdbc.execute("""
				INSERT INTO nums
				SELECT a.d + b.d * 10 + c.d * 100 + e.d * 1000 + f.d * 10000
				FROM digits a, digits b, digits c, digits e, digits f
				""");
		jdbc.update("""
				INSERT INTO members (id, provider, provider_user_id, nickname, nickname_key, created_at)
				SELECT n + 1, 'google', CONCAT('bench-', n), CONCAT('회원', n), CONCAT('회원', n), NOW(3)
				FROM nums WHERE n < ?
				""", MEMBERS);
		jdbc.update("""
				INSERT INTO albums (id, title, title_key, artist_label, search_text, release_date, track_count, cover_video_id)
				VALUES (1, '앨범', '앨범', '가수', '앨범', '2020-01-01', 3, 'cover')
				""");
		for (long track : TRACKS) {
			jdbc.update("""
					INSERT INTO album_tracks (id, album_id, title, title_key, artist_credit, search_text, release_date, youtube_video_id)
					VALUES (?, 1, '노래', '노래', '가수', '노래', '2020-01-01', 'video')
					""", track);
			// 회원 m의 j번째 소름입니다. 여섯 대목 근처에 몰리고, 같은 회원의 다음 소름은 37초씩 밀려 같은 초에 겹치지 않습니다.
			jdbc.update("""
					INSERT INTO chills (client_key, member_id, album_track_id, position_ms, marked_at)
					SELECT CONCAT('b-', ?, '-', n), MOD(n, ?) + 1, ?,
					       MOD(ELT(MOD(MOD(n, ?), 6) + 1, 30, 62, 95, 140, 171, 205) + MOD(MOD(n, ?) * 7919, 9)
					           + FLOOR(n / ?) * 37, 240) * 1000,
					       NOW(3)
					FROM nums WHERE n < ?
					""", track, MEMBERS, track, MEMBERS, MEMBERS, MEMBERS, SIZES.get(track));
		}
		jdbc.update("""
				INSERT INTO chill_points (chill_id, sentiment, music_element)
				SELECT id, IF(MOD(id, 4) = 0, 'DISAPPOINTING', 'POSITIVE'),
				       ELT(MOD(id, 7) + 1, 'MELODY', 'LYRICS', 'VOCAL', 'MOOD', 'INSTRUMENT', 'RHYTHM', 'HARMONY')
				FROM chills
				""");
		jdbc.update("""
				INSERT INTO chill_points (chill_id, sentiment, music_element)
				SELECT id, 'POSITIVE',
				       ELT(MOD(id + 3, 7) + 1, 'MELODY', 'LYRICS', 'VOCAL', 'MOOD', 'INSTRUMENT', 'RHYTHM', 'HARMONY')
				FROM chills WHERE MOD(id, 3) = 0 AND MOD(id, 4) <> 0
				""");
		jdbc.update("""
				INSERT INTO impressions (chill_id, body, body_version, hidden, created_at)
				SELECT id, REPEAT('노래를 듣다가 마음이 움직였어요. ', 10), 1, FALSE, NOW(3)
				FROM chills WHERE MOD(id, 3) = 0
				""");
		jdbc.update("""
				INSERT INTO impression_agreements (impression_id, member_id, created_at)
				SELECT i.id, MOD(c.member_id + n.n, ?) + 1, NOW(3)
				FROM impressions i JOIN chills c ON c.id = i.chill_id JOIN nums n ON n.n BETWEEN 1 AND MOD(i.id, 5)
				""", MEMBERS);
		jdbc.execute("ANALYZE TABLE chills, chill_points, impressions, impression_agreements");
	}

	/** 데우기 뒤 여러 번 실행한 시간의 중앙값입니다. 지도는 응답 전체의 해시를 함께 남겨 전후 결과가 같은지 비교합니다. */
	private static Row time(long trackId, String what, Supplier<Measured> run) {
		Measured result = null;
		for (int i = 0; i < WARMUP; i++) {
			result = run.get();
		}
		double[] ms = new double[REPS];
		for (int i = 0; i < REPS; i++) {
			long start = System.nanoTime();
			run.get();
			ms[i] = (System.nanoTime() - start) / 1_000_000.0;
		}
		Arrays.sort(ms);
		return new Row(trackId, what, (ms[REPS / 2 - 1] + ms[REPS / 2]) / 2, result.size(),
				result.text() == null ? "" : "`" + digest(result.text()) + "`");
	}

	private static String digest(String text) {
		try {
			byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hash, 0, 6);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	private String report(String label, List<Row> rows) {
		StringBuilder md = new StringBuilder();
		md.append("# 소름 지도 응답 시간: ").append(label).append("\n\n");
		md.append("- 측정일: ").append(LocalDate.now()).append('\n');
		md.append("- 환경: MySQL %s · 회원 %,d명 · 소름 %,d건 · 포인트 %,d건 · 감상 %,d편 · 공감 %,d건\n".formatted(
				jdbc.queryForObject("SELECT VERSION()", String.class), MEMBERS,
				jdbc.queryForObject("SELECT COUNT(*) FROM chills", Long.class),
				jdbc.queryForObject("SELECT COUNT(*) FROM chill_points", Long.class),
				jdbc.queryForObject("SELECT COUNT(*) FROM impressions", Long.class),
				jdbc.queryForObject("SELECT COUNT(*) FROM impression_agreements", Long.class)));
		md.append("- 방법: `ChillMapService.map`을 로그인하지 않은 상태로 호출. 데우기 %d회 뒤 %d회 실행한 시간의 중앙값. "
				.formatted(WARMUP, REPS));
		md.append("└ 줄은 지도 안의 단계를 따로 잰 것입니다. 결과 해시는 응답 전체의 SHA-256 앞부분입니다.\n\n");
		md.append("| 소름 수 | 측정 | 중앙값(ms) | 크기 | 결과 해시 |\n|---:|---|---:|---|---|\n");
		for (Row row : rows) {
			md.append("| %,d | %s | %.1f | %s | %s |\n".formatted(SIZES.get(row.trackId()), row.what(), row.medianMs(),
					row.size(), row.digest()));
		}
		return md.toString();
	}
}
