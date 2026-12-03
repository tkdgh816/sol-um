-- 개발용 DB에서 기존 13개 수록곡의 시드를 정리합니다.
-- mysql --default-character-set=utf8mb4 -u <사용자> -p <데이터베이스> < db/unseed-chills.sql
-- 대상 감상에 실제 회원이 남긴 공감·신고도 함께 삭제됩니다.
-- 다른 곡의 소름이나 다른 감상에 남긴 공감·신고가 있는 시드 계정은 보존합니다.
START TRANSACTION;

CREATE TEMPORARY TABLE seed_chills (
    id BIGINT PRIMARY KEY,
    member_id BIGINT NOT NULL
) ENGINE=InnoDB;
INSERT INTO seed_chills
SELECT c.id, c.member_id FROM chills c
JOIN members m ON m.id = c.member_id
WHERE m.provider = 'seed' AND m.provider_user_id REGEXP '^seed-[1-9][0-9]*$'
    AND c.album_track_id IN (19286, 18601, 8187, 19044, 9636, 21324, 18592, 16370, 8193, 16274, 18421, 22564, 26113);

CREATE TEMPORARY TABLE seed_members (id BIGINT PRIMARY KEY) ENGINE=InnoDB;
INSERT INTO seed_members SELECT DISTINCT member_id FROM seed_chills;
CREATE TEMPORARY TABLE seed_impressions (id BIGINT PRIMARY KEY) ENGINE=InnoDB;
INSERT INTO seed_impressions SELECT i.id FROM impressions i JOIN seed_chills c ON c.id = i.chill_id;

DELETE a FROM impression_agreements a JOIN seed_impressions i ON i.id = a.impression_id;
DELETE r FROM impression_reports r JOIN seed_impressions i ON i.id = r.impression_id;
DELETE i FROM impressions i JOIN seed_impressions s ON s.id = i.id;
DELETE p FROM chill_points p JOIN seed_chills c ON c.id = p.chill_id;
DELETE c FROM chills c JOIN seed_chills s ON s.id = c.id;

DELETE s FROM seed_members s
WHERE EXISTS (SELECT 1 FROM chills c WHERE c.member_id = s.id)
   OR EXISTS (SELECT 1 FROM impression_agreements a WHERE a.member_id = s.id)
   OR EXISTS (SELECT 1 FROM impression_reports r WHERE r.member_id = s.id);

DELETE t FROM refresh_tokens t JOIN seed_members m ON m.id = t.member_id;
DELETE m FROM members m JOIN seed_members s ON s.id = m.id;

COMMIT;
DROP TEMPORARY TABLE seed_impressions, seed_members, seed_chills;
