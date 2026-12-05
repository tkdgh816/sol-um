-- 곡 찾기에 FULLTEXT 색인을 더합니다. 이미 수록곡이 적재된 DB에 한 번 실행합니다. 새로 만드는 DB는 db/schema.sql에 이미 들어 있습니다.
--   mysql -u <사용자> -p <데이터베이스> < db/migrations/2026-12-05-search-fulltext.sql
--
-- 열과 색인을 더하기만 하므로 지금 코드는 그대로 동작합니다. 이 스크립트를 먼저 실행한 뒤 새 코드를 배포합니다.
-- 실행 전에 SELECT @@ngram_token_size; 가 2인지 확인합니다. 서버 시작 때만 정할 수 있는 값이며, 검색 코드가 2를 전제로 합니다.
-- 수록곡 11만 행 기준으로 몇 초 걸립니다. 첫 FULLTEXT 색인을 만들 때 테이블을 다시 만들며 FTS_DOC_ID 열을 더한다는 경고가 나올 수 있습니다.

-- 영어 불용어(a, i, the 등)가 든 2글자 조각을 색인에서 빼지 않도록, 색인을 만드는 이 세션에서 불용어를 끕니다.
SET SESSION innodb_ft_enable_stopword = OFF;

ALTER TABLE album_tracks
    ADD COLUMN artist_key VARCHAR(255) AS (REGEXP_REPLACE(LOWER(artist_credit), '[[:space:]]+', '')) STORED NOT NULL
    AFTER artist_credit;

-- InnoDB는 ALTER TABLE 한 번에 FULLTEXT 색인을 하나씩만 더합니다.
ALTER TABLE album_tracks ADD FULLTEXT INDEX ft_album_tracks_search (search_text) WITH PARSER ngram;
ALTER TABLE album_tracks ADD FULLTEXT INDEX ft_album_tracks_artist (artist_key) WITH PARSER ngram;
ALTER TABLE albums ADD FULLTEXT INDEX ft_albums_search (search_text) WITH PARSER ngram;
