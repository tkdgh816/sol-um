-- 수록곡 CSV를 MySQL 8에 적재합니다. 애플리케이션은 수록곡을 적재하지 않으므로 서버를 쓰기 전에 한 번 실행합니다.
--
-- 준비
--   1. 테이블이 있어야 합니다. db/schema.sql을 먼저 실행합니다.
--   2. 서버에서 local_infile을 켭니다:  SET GLOBAL local_infile = 1;
--   3. 프로젝트 폴더에서 실행합니다. 아래 CSV 경로는 실행한 위치를 기준으로 합니다.
--        mysql --local-infile=1 -u <사용자> -p <데이터베이스> < db/load-catalog.sql
--
-- 이미 수록곡이 있으면 기본 키가 겹쳐 실패하고 수록곡은 바뀌지 않습니다. 이때 임시 테이블 catalog_csv가 남으므로
-- DROP TABLE catalog_csv; 로 지웁니다.
--
-- 검색용 열(title_key, search_text)은 소문자로 바꾸고 공백을 모두 없앤 값입니다. 검색 코드(SearchText)가 검색어에 같은 규칙을
-- 적용하므로, 한쪽을 바꾸면 다른 쪽도 바꾸고 다시 적재합니다.
--
-- 끝나면 건수를 출력합니다. 현재 CSV로는 albums 26159, album_tracks 110665이어야 합니다.

SET SESSION group_concat_max_len = 1000000;

DROP TABLE IF EXISTS catalog_csv;
CREATE TABLE catalog_csv (
    track_id BIGINT NOT NULL,
    album_id BIGINT NOT NULL,
    album_title VARCHAR(255) NOT NULL,
    track_title VARCHAR(255) NOT NULL,
    artist_credit VARCHAR(255) NOT NULL,
    youtube_video_id VARCHAR(64) NOT NULL,
    release_date VARCHAR(10) NOT NULL,
    PRIMARY KEY (track_id),
    INDEX ix_catalog_csv_album (album_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- 값 안의 큰따옴표는 두 번 적혀 있고("") 역슬래시는 글자 그대로입니다.
-- 줄 끝은 LF여야 합니다. Windows에서도 LF로 받도록 .gitattributes에 정해 두었습니다.
LOAD DATA LOCAL INFILE 'db/catalog/album_tracks.csv'
INTO TABLE catalog_csv
CHARACTER SET utf8mb4
FIELDS TERMINATED BY ',' ENCLOSED BY '"' ESCAPED BY ''
LINES TERMINATED BY '\n'
IGNORE 1 LINES
(track_id, album_id, album_title, track_title, artist_credit, youtube_video_id, release_date);

START TRANSACTION;

-- 앨범은 CSV에 따로 없으므로 수록곡에서 만듭니다. 앨범명·발매일·표지는 수록곡 ID가 가장 작은 곡을 따릅니다.
INSERT INTO albums (id, title, title_key, artist_label, search_text, release_date, track_count, cover_video_id)
SELECT a.album_id,
       f.album_title,
       REGEXP_REPLACE(LOWER(f.album_title), '[[:space:]]+', ''),
       IF(a.artist_count = 1, f.artist_credit, '여러 가수'),
       CONCAT(REGEXP_REPLACE(LOWER(f.album_title), '[[:space:]]+', ''), '\n', a.artist_keys),
       f.release_date,
       a.track_count,
       f.youtube_video_id
FROM (SELECT album_id,
             MIN(track_id) AS first_track_id,
             COUNT(*) AS track_count,
             COUNT(DISTINCT artist_credit) AS artist_count,
             GROUP_CONCAT(DISTINCT REGEXP_REPLACE(LOWER(artist_credit), '[[:space:]]+', '') SEPARATOR '\n') AS artist_keys
      FROM catalog_csv
      GROUP BY album_id) a
JOIN catalog_csv f ON f.track_id = a.first_track_id;

INSERT INTO album_tracks (id, album_id, title, title_key, artist_credit, search_text, release_date, youtube_video_id)
SELECT track_id,
       album_id,
       track_title,
       REGEXP_REPLACE(LOWER(track_title), '[[:space:]]+', ''),
       artist_credit,
       CONCAT(REGEXP_REPLACE(LOWER(track_title), '[[:space:]]+', ''), '\n',
              REGEXP_REPLACE(LOWER(artist_credit), '[[:space:]]+', ''), '\n',
              REGEXP_REPLACE(LOWER(album_title), '[[:space:]]+', '')),
       release_date,
       youtube_video_id
FROM catalog_csv;

COMMIT;

DROP TABLE catalog_csv;

SELECT (SELECT COUNT(*) FROM albums) AS albums, (SELECT COUNT(*) FROM album_tracks) AS album_tracks;
