-- db/seed-chills.sql로 넣은 임의 데이터를 모두 지웁니다. 모든 곡의 것을 함께 지웁니다.
--   mysql -u <사용자> -p <데이터베이스> < db/unseed-chills.sql
-- provider가 'seed'인 회원과 그 회원의 소름·포인트·감상·공감·신고를 지웁니다.
-- 실제 회원이 이 감상들에 남긴 공감과 신고도 함께 지워집니다.

CREATE TEMPORARY TABLE seed_members AS SELECT id FROM members WHERE provider = 'seed';
CREATE TEMPORARY TABLE seed_chills AS SELECT id FROM chills WHERE member_id IN (SELECT id FROM seed_members);
CREATE TEMPORARY TABLE seed_impressions AS SELECT id FROM impressions WHERE chill_id IN (SELECT id FROM seed_chills);

DELETE FROM impression_agreements WHERE impression_id IN (SELECT id FROM seed_impressions);
DELETE FROM impression_agreements WHERE member_id IN (SELECT id FROM seed_members);
DELETE FROM impression_reports WHERE impression_id IN (SELECT id FROM seed_impressions);
DELETE FROM impression_reports WHERE member_id IN (SELECT id FROM seed_members);
DELETE FROM impressions WHERE id IN (SELECT id FROM seed_impressions);
DELETE FROM chill_points WHERE chill_id IN (SELECT id FROM seed_chills);
DELETE FROM chills WHERE id IN (SELECT id FROM seed_chills);
DELETE FROM refresh_tokens WHERE member_id IN (SELECT id FROM seed_members);
DELETE FROM members WHERE id IN (SELECT id FROM seed_members);

DROP TEMPORARY TABLE seed_impressions, seed_chills, seed_members;
