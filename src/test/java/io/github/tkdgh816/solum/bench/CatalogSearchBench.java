package io.github.tkdgh816.solum.bench;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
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
import java.util.function.Supplier;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.testcontainers.containers.Container.ExecResult;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.MountableFile;

import io.github.tkdgh816.solum.domain.catalog.SearchSort;
import io.github.tkdgh816.solum.domain.catalog.SearchText;
import io.github.tkdgh816.solum.repository.catalog.CatalogSearchRepository;

/**
 * 곡 찾기 쿼리의 응답 시간을 잽니다. 실제 수록곡 전체를 적재한 MySQL에서 {@link CatalogSearchRepository}를 그대로 호출하므로, 쿼리를
 * 바꾼 뒤 다시 실행하면 같은 조건의 전후 비교가 됩니다.
 *
 * <p>
 * {@code ./gradlew bench -Pbench.label=<이름>}으로 실행하면 db/bench/results/&lt;이름&gt;.md에 결과를 씁니다. 일반 테스트({@code test})에서는
 * 실행하지 않습니다.
 */
@Tag("bench")
class CatalogSearchBench {

	/** 1글자, 결과가 많은 말(한·영), 아티스트, 드문 말, 두 단어입니다. */
	private static final List<String> TERMS = List.of("너", "사랑", "love", "아이유", "그리움", "아이유 좋은날");
	/** 첫 화면의 갈래별 미리보기와 같게 소름순 첫 쪽(10건 + 다음 쪽 확인 1건)을 읽습니다. */
	private static final int LIMIT = 11;
	private static final int WARMUP = 2;
	private static final int REPS = 10;

	private record Row(String term, String kind, double medianMs, int rows, String digest) {
	}

	@Test
	void measure() throws Exception {
		String label = System.getProperty("bench.label", "local");
		try (MySQLContainer mysql = new MySQLContainer("mysql:8.4").withUsername("root").withCommand("--local-infile=1")
				.withCopyFileToContainer(MountableFile.forHostPath("db"), "/work/db")) {
			mysql.start();
			for (String script : List.of("db/schema.sql", "db/load-catalog.sql", "db/seed-chills.sql",
					"db/seed-recommendations.sql")) {
				load(mysql, script);
			}

			SingleConnectionDataSource dataSource = new SingleConnectionDataSource(mysql.getJdbcUrl(),
					mysql.getUsername(), mysql.getPassword(), true);
			try {
				NamedParameterJdbcTemplate jdbc = new NamedParameterJdbcTemplate(dataSource);
				CatalogSearchRepository search = new CatalogSearchRepository(jdbc);

				List<Row> rows = new ArrayList<>();
				for (String term : TERMS) {
					List<String> words = SearchText.words(term);
					rows.add(time(term, "수록곡", () -> search.tracks(words, null, SearchSort.CHILLS, 0, LIMIT)));
					rows.add(time(term, "아티스트", () -> search.artists(words, SearchSort.CHILLS, 0, LIMIT)));
					rows.add(time(term, "앨범", () -> search.albums(words, SearchSort.CHILLS, 0, LIMIT)));
				}

				Path out = Path.of("db/bench/results", label + ".md");
				Files.createDirectories(out.getParent());
				Files.writeString(out, report(label, environment(jdbc), rows));
				assertThat(out).exists();
			} finally {
				dataSource.destroy();
			}
		}
	}

	private static void load(MySQLContainer mysql, String script) throws IOException, InterruptedException {
		ExecResult result = mysql.execInContainer("sh", "-c", "cd /work && mysql --local-infile=1 -u%s -p%s %s < %s"
				.formatted(mysql.getUsername(), mysql.getPassword(), mysql.getDatabaseName(), script));
		assertThat(result.getExitCode()).as(script + ": " + result.getStderr()).isZero();
	}

	/** 데우기 뒤 여러 번 실행한 시간의 중앙값입니다. 결과 전체의 해시를 함께 남겨 전후 결과가 같은지 비교합니다. */
	private static Row time(String term, String kind, Supplier<List<?>> query) {
		List<?> result = null;
		for (int i = 0; i < WARMUP; i++) {
			result = query.get();
		}
		double[] ms = new double[REPS];
		for (int i = 0; i < REPS; i++) {
			long start = System.nanoTime();
			query.get();
			ms[i] = (System.nanoTime() - start) / 1_000_000.0;
		}
		Arrays.sort(ms);
		return new Row(term, kind, (ms[REPS / 2 - 1] + ms[REPS / 2]) / 2, result.size(), digest(result.toString()));
	}

	private static String digest(String text) {
		try {
			byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hash, 0, 6);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	private static String environment(NamedParameterJdbcTemplate jdbc) {
		var sql = jdbc.getJdbcTemplate();
		return "MySQL %s · 수록곡 %,d행 · 앨범 %,d행 · 소름 %,d건".formatted(
				sql.queryForObject("SELECT VERSION()", String.class),
				sql.queryForObject("SELECT COUNT(*) FROM album_tracks", Long.class),
				sql.queryForObject("SELECT COUNT(*) FROM albums", Long.class),
				sql.queryForObject("SELECT COUNT(*) FROM chills", Long.class));
	}

	private static String report(String label, String environment, List<Row> rows) {
		StringBuilder md = new StringBuilder();
		md.append("# 곡 찾기 응답 시간: ").append(label).append("\n\n");
		md.append("- 측정일: ").append(LocalDate.now()).append('\n');
		md.append("- 환경: ").append(environment).append('\n');
		md.append("- 방법: 소름순 첫 쪽(LIMIT %d), 데우기 %d회 뒤 %d회 실행한 시간의 중앙값. 결과 해시는 반환된 행 전체의 SHA-256 앞부분입니다.\n\n"
				.formatted(LIMIT, WARMUP, REPS));
		md.append("| 검색어 | 갈래 | 중앙값(ms) | 결과 수 | 결과 해시 |\n|---|---|---:|---:|---|\n");
		for (Row row : rows) {
			md.append("| %s | %s | %.1f | %d | `%s` |\n".formatted(row.term(), row.kind(), row.medianMs(), row.rows(),
					row.digest()));
		}
		md.append("\n첫 화면은 세 갈래를 함께 읽으므로 검색어별 합계가 곡 찾기 한 번의 DB 시간입니다.\n\n");
		md.append("| 검색어 | 합계(ms) |\n|---|---:|\n");
		for (String term : TERMS) {
			double total = rows.stream().filter(r -> r.term().equals(term)).mapToDouble(Row::medianMs).sum();
			md.append("| %s | %.1f |\n".formatted(term, total));
		}
		return md.toString();
	}
}
