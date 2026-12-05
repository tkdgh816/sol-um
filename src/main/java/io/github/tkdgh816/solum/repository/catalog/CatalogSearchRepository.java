package io.github.tkdgh816.solum.repository.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import io.github.tkdgh816.solum.domain.catalog.SearchSort;
import io.github.tkdgh816.solum.domain.catalog.SearchText;
import io.github.tkdgh816.solum.dto.response.AlbumResult;
import io.github.tkdgh816.solum.dto.response.ArtistResult;
import io.github.tkdgh816.solum.dto.response.TrackResult;

/**
 * 곡 찾기 결과를 소름 수와 함께 읽습니다. 소름 수로 정렬하려면 검색어에 맞는 결과마다 소름을 세야 하므로 SQL로 씁니다.
 * limit은 한 번에 읽을 건수에 하나를 더한 값을 넘겨 다음 쪽이 있는지 확인합니다.
 *
 * <p>
 * 단어가 들어 있는지는 {@code LIKE '%단어%'}로 정합니다. 이 조건은 색인을 쓰지 못해 표 전체를 훑으므로, 색인할 수 있는 단어가 있으면
 * FULLTEXT(ngram) 조건을 함께 걸어 먼저 후보를 좁힙니다. FULLTEXT는 LIKE가 찾는 행을 빠짐없이 찾고 몇 행을 더 찾을 뿐이어서(필드
 * 경계에 걸친 조각 등), LIKE가 그대로 걸러 결과는 LIKE만 쓸 때와 같습니다. 판단 근거는 docs/decisions/검색 FULLTEXT 전환.md에 있습니다.
 */
@Repository
public class CatalogSearchRepository {

	/** MySQL의 ngram_token_size입니다. 이보다 짧은 단어는 FULLTEXT로 찾지 못합니다. */
	private static final int NGRAM_TOKEN_SIZE = 2;

	private final NamedParameterJdbcTemplate jdbc;

	public CatalogSearchRepository(NamedParameterJdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	/** artist가 있으면 그 아티스트 표기와 같은 수록곡만 찾습니다. */
	public List<TrackResult> tracks(List<String> words, String artist, SearchSort sort, int offset, int limit) {
		MapSqlParameterSource params = page(offset, limit);
		List<String> where = matching("t.search_text", words, params);
		if (artist != null) {
			where.add("t.artist_credit = :artist");
			params.addValue("artist", artist);
		}
		String sql = """
				SELECT t.id, t.album_id, t.title, t.artist_credit, a.title AS album_title, t.release_date, a.track_count,
				       t.youtube_video_id, (SELECT COUNT(*) FROM chills c WHERE c.album_track_id = t.id) AS chill_count
				FROM album_tracks t JOIN albums a ON a.id = t.album_id
				WHERE %s
				ORDER BY %s t.title_key, t.title, t.id
				LIMIT :limit OFFSET :offset
				""".formatted(String.join(" AND ", where), byChills(sort));
		return jdbc.query(sql, params, (rs, i) -> new TrackResult(rs.getLong("id"), rs.getLong("album_id"),
				rs.getString("title"), rs.getString("artist_credit"), rs.getString("album_title"),
				rs.getString("release_date"), rs.getInt("track_count"), rs.getString("youtube_video_id"),
				rs.getLong("chill_count")));
	}

	public List<ArtistResult> artists(List<String> words, SearchSort sort, int offset, int limit) {
		MapSqlParameterSource params = page(offset, limit);
		String sql = """
				SELECT t.artist_credit, COUNT(DISTINCT t.id) AS track_count, COUNT(c.id) AS chill_count,
				       MIN(t.youtube_video_id) AS cover_video_id
				FROM album_tracks t LEFT JOIN chills c ON c.album_track_id = t.id
				WHERE %s
				GROUP BY t.artist_credit, t.artist_key
				ORDER BY %s t.artist_key, t.artist_credit
				LIMIT :limit OFFSET :offset
				""".formatted(String.join(" AND ", matching("t.artist_key", words, params)), byChills(sort));
		return jdbc.query(sql, params, (rs, i) -> new ArtistResult(rs.getString("artist_credit"),
				rs.getInt("track_count"), rs.getString("cover_video_id"), rs.getLong("chill_count")));
	}

	public List<AlbumResult> albums(List<String> words, SearchSort sort, int offset, int limit) {
		MapSqlParameterSource params = page(offset, limit);
		String sql = """
				SELECT a.id, a.title, a.artist_label, a.release_date, a.track_count, a.cover_video_id,
				       (SELECT COUNT(*) FROM album_tracks t JOIN chills c ON c.album_track_id = t.id
				        WHERE t.album_id = a.id) AS chill_count
				FROM albums a
				WHERE %s
				ORDER BY %s a.title_key, a.title, a.id
				LIMIT :limit OFFSET :offset
				""".formatted(String.join(" AND ", matching("a.search_text", words, params)), byChills(sort));
		return jdbc.query(sql, params, (rs, i) -> new AlbumResult(rs.getLong("id"), rs.getString("title"),
				rs.getString("artist_label"), rs.getString("release_date"), rs.getInt("track_count"),
				rs.getString("cover_video_id"), rs.getLong("chill_count")));
	}

	private static MapSqlParameterSource page(int offset, int limit) {
		return new MapSqlParameterSource().addValue("offset", offset).addValue("limit", limit);
	}

	private static String byChills(SearchSort sort) {
		return sort == SearchSort.CHILLS ? "chill_count DESC," : "";
	}

	/**
	 * 검색어의 단어가 모두 있는 결과입니다. 단어가 없으면 모든 결과입니다. column에는 같은 이름의 FULLTEXT 색인이 있어야 합니다
	 * (db/schema.sql).
	 */
	private static List<String> matching(String column, List<String> words, MapSqlParameterSource params) {
		List<String> where = new ArrayList<>(List.of("TRUE"));
		String phrases = words.stream().filter(CatalogSearchRepository::indexable).map(w -> "+\"" + w + "\"")
				.collect(Collectors.joining(" "));
		if (!phrases.isEmpty()) {
			where.add("MATCH(" + column + ") AGAINST(:phrases IN BOOLEAN MODE)");
			params.addValue("phrases", phrases);
		}
		for (int i = 0; i < words.size(); i++) {
			where.add(column + " LIKE :w" + i + " ESCAPE '!'");
			params.addValue("w" + i, "%" + SearchText.escapeLike(words.get(i)) + "%");
		}
		return where;
	}

	/**
	 * FULLTEXT로 찾아도 LIKE가 찾는 행을 놓치지 않는 단어입니다. ngram 조각 크기 이상이고 글자와 숫자로만 되어 있어야 합니다. 1글자 단어와
	 * 구두점이 든 단어(it's, k-pop)는 FULLTEXT로 하나도 찾지 못하므로 LIKE로만 찾습니다. 글자 수는 화면 문자가 아니라 코드 포인트로
	 * 셉니다. ngram이 그 단위로 자르기 때문입니다.
	 */
	static boolean indexable(String word) {
		return word.codePointCount(0, word.length()) >= NGRAM_TOKEN_SIZE
				&& word.codePoints().allMatch(Character::isLetterOrDigit);
	}
}
