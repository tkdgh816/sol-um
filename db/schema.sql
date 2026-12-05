-- MySQL 8용 테이블입니다. 서버는 테이블을 만들지 않으므로 서버를 쓰기 전에 직접 실행합니다.
--   mysql -u <사용자> -p <데이터베이스> < db/schema.sql
-- 이미 있는 테이블은 건너뜁니다. 일시는 UTC로 저장합니다. 이미 있는 DB는 db/migrations의 스크립트로 바꿉니다.

-- 곡 찾기의 FULLTEXT 색인(ngram)이 영어 불용어(a, i, the 등)가 든 2글자 조각을 빼지 않도록, 색인을 만드는 이 세션에서 불용어를 끕니다.
-- 켜 두면 rain, love 같은 검색어의 결과가 조용히 빠집니다.
SET SESSION innodb_ft_enable_stopword = OFF;

CREATE TABLE IF NOT EXISTS members (
    id BIGINT NOT NULL AUTO_INCREMENT,
    provider VARCHAR(16) NOT NULL,
    provider_user_id VARCHAR(255) NOT NULL,
    nickname VARCHAR(20) NOT NULL,
    nickname_key VARCHAR(20) NOT NULL,
    created_at DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_members_account UNIQUE (provider, provider_user_id),
    CONSTRAINT uq_members_nickname UNIQUE (nickname_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

CREATE TABLE IF NOT EXISTS albums (
    id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    title_key VARCHAR(255) NOT NULL,
    artist_label VARCHAR(255) NOT NULL,
    search_text TEXT NOT NULL,
    release_date VARCHAR(10) NOT NULL,
    track_count INT NOT NULL,
    cover_video_id VARCHAR(64) NOT NULL,
    PRIMARY KEY (id),
    FULLTEXT INDEX ft_albums_search (search_text) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

CREATE TABLE IF NOT EXISTS album_tracks (
    id BIGINT NOT NULL,
    album_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    title_key VARCHAR(255) NOT NULL,
    artist_credit VARCHAR(255) NOT NULL,
    -- 아티스트 검색에 쓰는 키입니다. search_text와 같은 규칙(소문자, 공백 제거)으로 저장해 둡니다.
    artist_key VARCHAR(255) AS (REGEXP_REPLACE(LOWER(artist_credit), '[[:space:]]+', '')) STORED NOT NULL,
    search_text TEXT NOT NULL,
    release_date VARCHAR(10) NOT NULL,
    youtube_video_id VARCHAR(64) NOT NULL,
    PRIMARY KEY (id),
    INDEX ix_album_tracks_album (album_id),
    FULLTEXT INDEX ft_album_tracks_search (search_text) WITH PARSER ngram,
    FULLTEXT INDEX ft_album_tracks_artist (artist_key) WITH PARSER ngram,
    CONSTRAINT fk_album_tracks_album FOREIGN KEY (album_id) REFERENCES albums (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- client_key는 화면이 소름을 남길 때 만든 값입니다. 같은 소름을 여러 번 보내도 한 번만 저장합니다.
-- position_ms는 초 단위로 내린 값만 저장합니다. 한 회원은 한 수록곡의 같은 초에 소름을 하나만 남깁니다.
CREATE TABLE IF NOT EXISTS chills (
    id BIGINT NOT NULL AUTO_INCREMENT,
    client_key VARCHAR(36) NOT NULL,
    member_id BIGINT NOT NULL,
    album_track_id BIGINT NOT NULL,
    position_ms INT NOT NULL,
    marked_at DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_chills_client_key UNIQUE (client_key),
    CONSTRAINT uq_chills_member_track_position UNIQUE (member_id, album_track_id, position_ms),
    INDEX ix_chills_track_position (album_track_id, position_ms, id),
    CONSTRAINT ck_chills_position CHECK (position_ms >= 0 AND position_ms % 1000 = 0),
    CONSTRAINT fk_chills_member FOREIGN KEY (member_id) REFERENCES members (id),
    CONSTRAINT fk_chills_album_track FOREIGN KEY (album_track_id) REFERENCES album_tracks (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

CREATE TABLE IF NOT EXISTS chill_points (
    id BIGINT NOT NULL AUTO_INCREMENT,
    chill_id BIGINT NOT NULL,
    sentiment VARCHAR(16) NOT NULL,
    music_element VARCHAR(16) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_chill_points_selection UNIQUE (chill_id, sentiment, music_element),
    CONSTRAINT fk_chill_points_chill FOREIGN KEY (chill_id) REFERENCES chills (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- 감상은 소름당 한 편이며 그 소름의 포인트 전체에 관한 글입니다.
-- body_version은 글을 수정할 때만 올립니다. 공감은 이 값을 바꾸지 않습니다.
CREATE TABLE IF NOT EXISTS impressions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    chill_id BIGINT NOT NULL,
    body TEXT NOT NULL,
    body_version INT NOT NULL,
    hidden BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_impressions_chill UNIQUE (chill_id),
    CONSTRAINT fk_impressions_chill FOREIGN KEY (chill_id) REFERENCES chills (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- 갱신 토큰은 해시만 저장합니다.
CREATE TABLE IF NOT EXISTS refresh_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    member_id BIGINT NOT NULL,
    token_hash CHAR(64) NOT NULL,
    expires_at DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_refresh_tokens_hash UNIQUE (token_hash),
    INDEX ix_refresh_tokens_member (member_id, expires_at),
    CONSTRAINT fk_refresh_tokens_member FOREIGN KEY (member_id) REFERENCES members (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

CREATE TABLE IF NOT EXISTS impression_agreements (
    id BIGINT NOT NULL AUTO_INCREMENT,
    impression_id BIGINT NOT NULL,
    member_id BIGINT NOT NULL,
    created_at DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_impression_agreements UNIQUE (impression_id, member_id),
    INDEX ix_impression_agreements_member (member_id),
    CONSTRAINT fk_impression_agreements_impression FOREIGN KEY (impression_id) REFERENCES impressions (id),
    CONSTRAINT fk_impression_agreements_member FOREIGN KEY (member_id) REFERENCES members (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- resolved는 운영자가 검토를 마친 신고입니다.
CREATE TABLE IF NOT EXISTS impression_reports (
    id BIGINT NOT NULL AUTO_INCREMENT,
    impression_id BIGINT NOT NULL,
    member_id BIGINT NOT NULL,
    reason VARCHAR(16) NOT NULL,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_impression_reports UNIQUE (impression_id, member_id),
    INDEX ix_impression_reports_member (member_id),
    INDEX ix_impression_reports_open (resolved, impression_id),
    CONSTRAINT fk_impression_reports_impression FOREIGN KEY (impression_id) REFERENCES impressions (id),
    CONSTRAINT fk_impression_reports_member FOREIGN KEY (member_id) REFERENCES members (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;
