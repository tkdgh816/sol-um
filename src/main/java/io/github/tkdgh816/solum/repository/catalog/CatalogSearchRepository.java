package io.github.tkdgh816.solum.repository.catalog;

import java.util.ArrayList;
import java.util.List;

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
 */
@Repository
public class CatalogSearchRepository {

	/** 아티스트는 수록곡의 아티스트 표기입니다. db/load-catalog.sql이 search_text를 만드는 규칙으로 맞춥니다. */
	private static final String ARTIST_KEY = "REGEXP_REPLACE(LOWER(t.artist_credit), '[[:space:]]+', '')";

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
				GROUP BY t.artist_credit
				ORDER BY %s %s, t.artist_credit
				LIMIT :limit OFFSET :offset
				""".formatted(String.join(" AND ", matching(ARTIST_KEY, words, params)), byChills(sort), ARTIST_KEY);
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

	/** 검색어의 단어가 모두 있는 결과입니다. 단어가 없으면 모든 결과입니다. */
	private static List<String> matching(String column, List<String> words, MapSqlParameterSource params) {
		List<String> where = new ArrayList<>(List.of("TRUE"));
		for (int i = 0; i < words.size(); i++) {
			where.add(column + " LIKE :w" + i + " ESCAPE '!'");
			params.addValue("w" + i, "%" + SearchText.escapeLike(words.get(i)) + "%");
		}
		return where;
	}
}
