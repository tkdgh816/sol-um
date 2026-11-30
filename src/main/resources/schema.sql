-- Initial schema for the mysql:lts Docker image. Supply DATETIME values in UTC.
CREATE SCHEMA IF NOT EXISTS solum DEFAULT CHARACTER SET utf8mb4;
USE solum;

CREATE TABLE members (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(3) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

CREATE TABLE login_accounts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    member_id BIGINT NOT NULL,
    provider VARCHAR(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    provider_user_id VARCHAR(255) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    linked_at DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_login_accounts_external_account (provider, provider_user_id),
    UNIQUE KEY uq_login_accounts_member_provider (member_id, provider),
    CONSTRAINT ck_login_accounts_provider CHECK (provider IN ('GOOGLE', 'NAVER', 'KAKAO')),
    CONSTRAINT fk_login_accounts_member FOREIGN KEY (member_id) REFERENCES members (id)
) ENGINE=InnoDB;

CREATE TABLE songs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    catalog_song_key BINARY(32) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_songs_catalog (catalog_song_key)
) ENGINE=InnoDB;

CREATE TABLE albums (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    source_album_provider VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NULL,
    source_album_id VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_albums_source (source_album_provider, source_album_id)
) ENGINE=InnoDB;

CREATE TABLE album_tracks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    song_id BIGINT NOT NULL,
    album_id BIGINT NULL,
    artist_credit VARCHAR(255) NOT NULL,
    version_label VARCHAR(100) NULL,
    youtube_video_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    catalog_track_key VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_album_tracks_catalog (catalog_track_key),
    INDEX ix_album_tracks_song (song_id),
    INDEX ix_album_tracks_album (album_id),
    CONSTRAINT fk_album_tracks_song FOREIGN KEY (song_id) REFERENCES songs (id),
    CONSTRAINT fk_album_tracks_album FOREIGN KEY (album_id) REFERENCES albums (id)
) ENGINE=InnoDB;

CREATE TABLE chills (
    id BIGINT NOT NULL AUTO_INCREMENT,
    member_id BIGINT NOT NULL,
    album_track_id BIGINT NOT NULL,
    position_ms INT NOT NULL,
    marked_at DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    INDEX ix_chills_member_track_marked (member_id, album_track_id, marked_at, id),
    INDEX ix_chills_member_track_position (member_id, album_track_id, position_ms, id),
    INDEX ix_chills_track_position (album_track_id, position_ms, id),
    CONSTRAINT ck_chills_position CHECK (position_ms >= 0),
    CONSTRAINT fk_chills_member FOREIGN KEY (member_id) REFERENCES members (id),
    CONSTRAINT fk_chills_album_track FOREIGN KEY (album_track_id) REFERENCES album_tracks (id)
) ENGINE=InnoDB;

CREATE TABLE chill_points (
    id BIGINT NOT NULL AUTO_INCREMENT,
    chill_id BIGINT NOT NULL,
    sentiment VARCHAR(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    music_element VARCHAR(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_chill_points_selection (chill_id, sentiment, music_element),
    UNIQUE KEY uq_chill_points_chill_id (chill_id, id),
    CONSTRAINT ck_chill_points_sentiment CHECK (sentiment IN ('POSITIVE', 'DISAPPOINTING')),
    CONSTRAINT ck_chill_points_music_element CHECK (
        music_element IN ('MELODY', 'LYRICS', 'VOCAL', 'MOOD', 'INSTRUMENT', 'RHYTHM', 'HARMONY')
    ),
    CONSTRAINT fk_chill_points_chill FOREIGN KEY (chill_id) REFERENCES chills (id)
) ENGINE=InnoDB;

CREATE TABLE impressions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    chill_id BIGINT NOT NULL,
    body TEXT NOT NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_impressions_chill_id (chill_id, id),
    CONSTRAINT fk_impressions_chill FOREIGN KEY (chill_id) REFERENCES chills (id)
) ENGINE=InnoDB;

CREATE TABLE impression_points (
    chill_id BIGINT NOT NULL,
    impression_id BIGINT NOT NULL,
    chill_point_id BIGINT NOT NULL,
    PRIMARY KEY (impression_id, chill_point_id),
    CONSTRAINT fk_impression_points_impression
        FOREIGN KEY (chill_id, impression_id) REFERENCES impressions (chill_id, id),
    CONSTRAINT fk_impression_points_chill_point
        FOREIGN KEY (chill_id, chill_point_id) REFERENCES chill_points (chill_id, id)
) ENGINE=InnoDB;

CREATE TABLE impression_agreements (
    impression_id BIGINT NOT NULL,
    member_id BIGINT NOT NULL,
    created_at DATETIME(3) NOT NULL,
    PRIMARY KEY (impression_id, member_id),
    CONSTRAINT fk_impression_agreements_impression FOREIGN KEY (impression_id) REFERENCES impressions (id),
    CONSTRAINT fk_impression_agreements_member FOREIGN KEY (member_id) REFERENCES members (id)
) ENGINE=InnoDB;
