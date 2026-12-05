package io.github.tkdgh816.solum.repository.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.MountableFile;

import io.github.tkdgh816.solum.domain.catalog.SearchSort;
import io.github.tkdgh816.solum.domain.catalog.SearchText;
import io.github.tkdgh816.solum.dto.response.AlbumResult;
import io.github.tkdgh816.solum.dto.response.ArtistResult;
import io.github.tkdgh816.solum.dto.response.TrackResult;

/**
 * 곡 찾기는 FULLTEXT로 후보를 좁히고 LIKE로 거릅니다. FULLTEXT만으로는 결과가 달라지는 경우(1글자, 구두점, 영어 불용어, 필드 경계)에도
 * LIKE만 쓸 때와 같은 결과가 나오는지 확인합니다. FULLTEXT 색인은 커밋된 행만 보므로 자료는 자동 커밋으로 넣습니다.
 */
@Testcontainers
class CatalogSearchRepositoryTest {

	@Container
	static MySQLContainer mysql = new MySQLContainer("mysql:8.4").withCopyFileToContainer(
			MountableFile.forHostPath("db/schema.sql"), "/docker-entrypoint-initdb.d/schema.sql");

	private static SingleConnectionDataSource dataSource;
	private static CatalogSearchRepository search;

	@BeforeAll
	static void setUp() {
		dataSource = new SingleConnectionDataSource(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword(), true);
		NamedParameterJdbcTemplate jdbc = new NamedParameterJdbcTemplate(dataSource);
		search = new CatalogSearchRepository(jdbc);

		album(jdbc, 1, "Real", "아이유");
		album(jdbc, 2, "꽃갈피", "아이유");
		album(jdbc, 3, "Crush", "Bon Jovi");
		album(jdbc, 4, "Rain", "비");
		album(jdbc, 5, "Rust", "Arch");
		album(jdbc, 6, "Hits", "블랙 핑크");
		track(jdbc, 11, 1, "좋은 날", "아이유", "Real");
		track(jdbc, 12, 2, "너의 의미", "아이유", "꽃갈피");
		track(jdbc, 13, 3, "It's My Life", "Bon Jovi", "Crush");
		track(jdbc, 14, 4, "Rain", "비", "Rain");
		// 제목 끝(re)과 가수명 앞(ar)이 이어지면 FULLTEXT는 rear를 찾지만 LIKE는 찾지 않습니다.
		track(jdbc, 15, 5, "Here", "Arch", "Rust");
		track(jdbc, 16, 6, "K-Pop Star", "블랙 핑크", "Hits");
	}

	@AfterAll
	static void tearDown() {
		dataSource.destroy();
	}

	@ParameterizedTest(name = "{0} → {1}")
	@DisplayName("수록곡은 검색어의 단어가 모두 든 곡만 찾는다")
	@CsvSource(delimiter = '|', textBlock = """
			아이유 좋은날 | 11
			너          | 12
			it's       | 13
			k-pop      | 16
			rain       | 14
			rear       |
			좋은날 너     |
			""")
	void findsTracksContainingEveryWord(String query, String expectedIds) {
		List<Long> ids = search.tracks(SearchText.words(query), null, SearchSort.NAME, 0, 20).stream()
				.map(TrackResult::id).toList();

		assertThat(ids).containsExactlyElementsOf(ids(expectedIds));
	}

	@Test
	@DisplayName("1글자 단어와 구두점이 든 단어는 FULLTEXT로 찾지 않는다")
	void indexesOnlyWordsFullTextCanFind() {
		assertThat(CatalogSearchRepository.indexable("사랑")).isTrue();
		assertThat(CatalogSearchRepository.indexable("love")).isTrue();
		assertThat(CatalogSearchRepository.indexable("o2")).isTrue();
		assertThat(CatalogSearchRepository.indexable("너")).isFalse();
		assertThat(CatalogSearchRepository.indexable("a")).isFalse();
		assertThat(CatalogSearchRepository.indexable("it's")).isFalse();
		assertThat(CatalogSearchRepository.indexable("k-pop")).isFalse();
	}

	@Test
	@DisplayName("아티스트는 띄어쓰기와 관계없이 찾는다")
	void findsArtistsIgnoringSpaces() {
		assertThat(search.artists(SearchText.words("블랙핑크"), SearchSort.NAME, 0, 20)).extracting(ArtistResult::name)
				.containsExactly("블랙 핑크");
		assertThat(search.artists(SearchText.words("아이유"), SearchSort.NAME, 0, 20)).singleElement()
				.satisfies(artist -> assertThat(artist.trackCount()).isEqualTo(2));
	}

	@Test
	@DisplayName("앨범은 앨범명과 아티스트로 찾는다")
	void findsAlbumsByTitleAndArtist() {
		assertThat(search.albums(SearchText.words("꽃갈피"), SearchSort.NAME, 0, 20)).extracting(AlbumResult::id)
				.containsExactly(2L);
		assertThat(search.albums(SearchText.words("아이유"), SearchSort.NAME, 0, 20)).extracting(AlbumResult::id)
				.containsExactlyInAnyOrder(1L, 2L);
	}

	private static List<Long> ids(String text) {
		return text == null ? List.of() : List.of(text.split(",")).stream().map(String::strip).map(Long::valueOf).toList();
	}

	private static void album(NamedParameterJdbcTemplate jdbc, long id, String title, String artist) {
		jdbc.getJdbcTemplate().update("""
				INSERT INTO albums (id, title, title_key, artist_label, search_text, release_date, track_count, cover_video_id)
				VALUES (?, ?, ?, ?, ?, '2020-01-01', 1, 'cover')
				""", id, title, SearchText.key(title), artist, SearchText.key(title) + "\n" + SearchText.key(artist));
	}

	/** search_text는 db/load-catalog.sql과 같은 규칙(제목, 가수명, 앨범명을 줄바꿈으로 이음)으로 만듭니다. */
	private static void track(NamedParameterJdbcTemplate jdbc, long id, long albumId, String title, String artist,
			String album) {
		jdbc.getJdbcTemplate().update("""
				INSERT INTO album_tracks (id, album_id, title, title_key, artist_credit, search_text, release_date, youtube_video_id)
				VALUES (?, ?, ?, ?, ?, ?, '2020-01-01', ?)
				""", id, albumId, title, SearchText.key(title), artist,
				SearchText.key(title) + "\n" + SearchText.key(artist) + "\n" + SearchText.key(album), "video" + id);
	}
}
