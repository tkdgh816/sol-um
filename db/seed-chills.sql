-- 소름 지도를 눈으로 확인하기 위한 임의 데이터입니다. 개발용 DB에서만 실행합니다.
--   mysql --default-character-set=utf8mb4 -u <사용자> -p <데이터베이스> < db/seed-chills.sql
-- 한글 닉네임과 감상이 깨지지 않도록 문자 집합을 utf8mb4로 지정합니다.
-- 지우려면 db/unseed-chills.sql을 실행합니다.
-- 만든 회원은 provider가 'seed'입니다. 실제 로그인 계정과 섞이지 않습니다.
-- 같은 곡에 다시 실행하면 이미 있는 소름은 건너뜁니다. 다시 채우려면 먼저 지웁니다.

-- 채울 곡입니다. 감상실 주소 /tracks/{번호}의 번호로 바꿉니다.
-- 19286은 태연의 「만찬가(Bansanka)」로 길이가 3:39(219000ms)입니다. 다른 곡으로 바꾸면 아래 시점도 그 곡 길이에 맞춥니다.
SET @track_id = 19286;

-- 봉우리 하나가 한 줄입니다. center_ms부터 3.6초 안에 people명이 소름을 남깁니다.
-- 2명 이상이면 구간으로 묶이고, 1명이면 개별 재생 시점의 점이 됩니다.
-- 곡 길이보다 뒤의 시점을 넣으면 지도가 그만큼 길어지므로 곡 길이 안에서 정합니다.
CREATE TEMPORARY TABLE seed_peaks (
    center_ms INT NOT NULL,
    people INT NOT NULL,
    sentiment VARCHAR(16) NOT NULL,
    music_element VARCHAR(16) NOT NULL
);
INSERT INTO seed_peaks VALUES
    (19000, 6, 'POSITIVE', 'INSTRUMENT'),
    (45000, 1, 'POSITIVE', 'LYRICS'),
    (71000, 14, 'POSITIVE', 'LYRICS'),
    (110000, 1, 'DISAPPOINTING', 'RHYTHM'),
    (147000, 9, 'POSITIVE', 'MELODY'),
    (168000, 3, 'DISAPPOINTING', 'HARMONY'),
    (190000, 1, 'POSITIVE', 'MOOD'),
    (205000, 20, 'POSITIVE', 'VOCAL');

-- 회원 30명
INSERT IGNORE INTO members (provider, provider_user_id, nickname, nickname_key, created_at)
WITH RECURSIVE numbers (i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM numbers WHERE i < 30)
SELECT 'seed', CONCAT('seed-', i), CONCAT('시드', LPAD(i, 2, '0')), CONCAT('시드', LPAD(i, 2, '0')), UTC_TIMESTAMP(3)
FROM numbers;

-- 소름: 봉우리마다 앞에서부터 people명이 하나씩 남깁니다. 재생 시점은 초 단위이므로 center_ms부터 0~3초 뒤에 흩어 둡니다.
-- 한 회원은 같은 초에 소름을 하나만 남기므로, 이미 있는 소름은 건너뜁니다.
INSERT IGNORE INTO chills (client_key, member_id, album_track_id, position_ms, marked_at)
SELECT UUID(), m.id, @track_id, p.center_ms + 1000 * MOD(m.rn, 4), UTC_TIMESTAMP(3)
FROM seed_peaks p
JOIN (SELECT id, ROW_NUMBER() OVER (ORDER BY id) AS rn FROM members WHERE provider = 'seed') m ON m.rn <= p.people;

-- 포인트: 봉우리에 정한 포인트를 붙입니다. 포인트가 있어야 지도에 나타납니다.
INSERT IGNORE INTO chill_points (chill_id, sentiment, music_element)
SELECT c.id, p.sentiment, p.music_element
FROM chills c
JOIN members m ON m.id = c.member_id AND m.provider = 'seed'
JOIN seed_peaks p ON c.position_ms BETWEEN p.center_ms AND p.center_ms + 3599
WHERE c.album_track_id = @track_id;

-- 세 명에 한 명은 ‘좋음 → 분위기’도 함께 남깁니다. 구간의 색 띠가 여러 색으로 보입니다.
INSERT IGNORE INTO chill_points (chill_id, sentiment, music_element)
SELECT c.id, 'POSITIVE', 'MOOD'
FROM chills c
JOIN members m ON m.id = c.member_id AND m.provider = 'seed'
WHERE c.album_track_id = @track_id AND MOD(c.id, 3) = 0;

-- 감상: 소름 둘에 하나꼴로 한 편씩 씁니다. 감상은 소름당 한 편이며 그 소름의 포인트 전체에 관한 글입니다.
INSERT INTO impressions (chill_id, body, body_version, hidden, created_at)
SELECT c.id,
       ELT(1 + MOD(c.id, 6),
           '여기서 숨을 들이쉬는 소리까지 노래처럼 들려요.',
           '볼륨을 낮춰도 이 대목은 끝까지 귀에 남아요. 한 번 더 돌려 들었어요.',
           '처음엔 몰랐는데 뒤에 깔린 기타가 이 소절을 다 받치고 있었네요.',
           '가사 한 줄이 그대로 박혀서 잠깐 멈췄어요.',
           '헤드폰으로 들으면 왼쪽에서 화음이 살짝 올라오는 게 들려요.',
           '여기서 박자가 반 박 밀리는 느낌이 좋아요.'),
       1, FALSE, UTC_TIMESTAMP(3)
FROM chills c
JOIN members m ON m.id = c.member_id AND m.provider = 'seed'
WHERE c.album_track_id = @track_id AND MOD(c.id, 2) = 0
  AND NOT EXISTS (SELECT 1 FROM impressions i WHERE i.chill_id = c.id);

-- 공감: 감상마다 받는 수가 달라지도록 일부 회원만 ‘나도’를 누릅니다. 자기 감상에는 누르지 않습니다.
INSERT IGNORE INTO impression_agreements (impression_id, member_id, created_at)
SELECT i.id, m.id, UTC_TIMESTAMP(3)
FROM impressions i
JOIN chills c ON c.id = i.chill_id AND c.album_track_id = @track_id
JOIN members author ON author.id = c.member_id AND author.provider = 'seed'
JOIN members m ON m.provider = 'seed' AND m.id <> c.member_id
WHERE MOD(i.id * 7 + m.id, 1 + MOD(i.id, 5)) = 0 AND MOD(i.id + m.id, 3) = 0;

DROP TEMPORARY TABLE seed_peaks;
