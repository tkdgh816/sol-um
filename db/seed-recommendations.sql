-- 곡 추천(“이 구간에서 소름 돋은 사람들이 좋아한 곡”)을 눈으로 확인하기 위한 임의 데이터입니다. 개발용 DB에서만 실행합니다.
--   mysql --default-character-set=utf8mb4 -u <사용자> -p <데이터베이스> < db/seed-recommendations.sql
-- db/seed-chills.sql을 먼저 실행해 기준 곡에 소름 지도를 만든 뒤에 실행합니다.
-- 지우려면 db/unseed-chills.sql을 실행합니다. 시드 회원의 모든 곡 소름이 함께 지워집니다.
-- 다시 실행해도 회원·곡마다 소름은 하나만 남습니다.
--
-- 추천은 구간 참여자가 ‘좋음’을 남긴 다른 곡을 참여자 수 순으로 보여 줍니다.
-- seed-chills.sql의 봉우리는 앞에서부터 people명(시드01부터)이 참여하므로 구간마다 참여자가 다릅니다.
-- 기준 곡 19286은 태연의 「만찬가(Bansanka)」(3:39)이고, 구간은 다음과 같습니다.
--   0:19  6명 (시드01~06)    1:11 14명 (시드01~14)    2:27  9명 (시드01~09)
--   2:48  3명 (시드01~03, ‘아쉬움’)    3:25 20명 (시드01~20)    시드21~30은 어느 구간에도 없습니다.
-- 그래서 곡마다 좋아한 회원의 범위를 다르게 두면, 어느 구간을 고르느냐에 따라 순위가 바뀝니다.

-- 기준 곡입니다. seed-chills.sql의 @track_id와 같게 둡니다. 이 곡에는 소름을 넣지 않습니다.
SET @track_id = 19286;

-- 한 줄이 한 곡입니다. 순번이 from_rn~to_rn이고 MOD(순번 - from_rn, step) = 0인 시드 회원이 소름을 남깁니다.
CREATE TEMPORARY TABLE seed_likes (
    track_id BIGINT NOT NULL,
    from_rn INT NOT NULL,
    to_rn INT NOT NULL,
    step INT NOT NULL,
    sentiment VARCHAR(16) NOT NULL,
    music_element VARCHAR(16) NOT NULL
);
INSERT INTO seed_likes VALUES
    -- 작은 구간일수록 위에 오는 곡
    (18601, 1, 3, 1, 'POSITIVE', 'LYRICS'),       -- 잔나비 · Time: 3명 구간 1위, 어디서나 3명
    (8187, 1, 6, 1, 'POSITIVE', 'VOCAL'),         -- 아이유 · 너의 의미: 6명 구간 1위
    (19044, 4, 9, 1, 'POSITIVE', 'MOOD'),         -- 백예린 · Can I B U: 3명 구간엔 없음, 9명 구간에서 6명
    -- 큰 구간에서만 올라오는 곡
    (9636, 7, 14, 1, 'POSITIVE', 'INSTRUMENT'),   -- 검정치마 · Wrong question: 14명 구간에서 8명
    (21324, 10, 20, 1, 'POSITIVE', 'MELODY'),     -- DAY6 · 해와 달처럼: 20명 구간 1위(11명)
    (18592, 15, 20, 1, 'POSITIVE', 'RHYTHM'),     -- 잔나비 · Come Back Home: 20명 구간에만 나옴
    -- 고르게 퍼진 곡
    (16370, 2, 20, 2, 'POSITIVE', 'HARMONY'),     -- BTS · Euphoria: 짝수 순번
    (8193, 3, 20, 3, 'POSITIVE', 'MELODY'),       -- 아이유 · 매일 그대와: 3의 배수 순번
    -- 같은 수로 묶이는 곡: 곡명 순으로 정렬되는지 봅니다
    (16274, 11, 14, 1, 'POSITIVE', 'VOCAL'),      -- BTS · Film out
    (18421, 11, 14, 1, 'POSITIVE', 'LYRICS'),     -- 악뮤 · Reality
    -- 추천에 나오면 안 되는 곡
    (22564, 1, 20, 1, 'DISAPPOINTING', 'MELODY'), -- 볼빨간사춘기 · Goodbye my love: ‘아쉬움’만 남김
    (26113, 21, 30, 1, 'POSITIVE', 'RHYTHM');     -- 아이브 · WAVE: 구간 밖 회원만 좋아함

-- 회원 30명. seed-chills.sql과 같은 회원이며 이미 있으면 건너뜁니다.
INSERT IGNORE INTO members (provider, provider_user_id, nickname, nickname_key, created_at)
WITH RECURSIVE numbers (i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM numbers WHERE i < 30)
SELECT 'seed', CONCAT('seed-', i), CONCAT('시드', LPAD(i, 2, '0')), CONCAT('시드', LPAD(i, 2, '0')), UTC_TIMESTAMP(3)
FROM numbers;

-- 소름: 회원·곡마다 하나씩 남깁니다. 이미 그 곡에 시드 소름이 있으면 건너뜁니다.
-- 추천 곡들의 길이를 따로 확인하지 않았으므로 시점은 0:30~2:00 사이의 초 단위로 둡니다.
INSERT INTO chills (client_key, member_id, album_track_id, position_ms, marked_at)
SELECT UUID(), m.id, l.track_id, 1000 * (30 + MOD(m.rn * 7, 90)), UTC_TIMESTAMP(3)
FROM seed_likes l
JOIN (SELECT id, ROW_NUMBER() OVER (ORDER BY id) AS rn FROM members WHERE provider = 'seed') m
  ON m.rn BETWEEN l.from_rn AND l.to_rn AND MOD(m.rn - l.from_rn, l.step) = 0
WHERE l.track_id <> @track_id
  AND NOT EXISTS (SELECT 1 FROM chills c WHERE c.member_id = m.id AND c.album_track_id = l.track_id);

-- 포인트: 곡에 정한 포인트를 붙입니다. 추천은 포인트의 평가(sentiment)로 셉니다.
INSERT IGNORE INTO chill_points (chill_id, sentiment, music_element)
SELECT c.id, l.sentiment, l.music_element
FROM chills c
JOIN members m ON m.id = c.member_id AND m.provider = 'seed'
JOIN seed_likes l ON l.track_id = c.album_track_id;

DROP TEMPORARY TABLE seed_likes;
