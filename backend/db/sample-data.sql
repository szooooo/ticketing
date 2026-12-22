-- =====================================================================
-- 샘플 데이터 (가상 콘서트)
-- 아티스트, 공연, 공연장 이름은 모두 가상이다.
--
-- 실행:  cd backend && mysql -u root -p --default-character-set=utf8mb4 ticketing < db/sample-data.sql
-- 주의:  회원(member, refresh_token)을 뺀 나머지 테이블을 모두 비우고 다시 넣는다.
--        예매·결제·리뷰 데이터도 함께 지워진다.
-- 전제:  테이블은 앱을 한 번 실행해서(ddl-auto: update) 이미 만들어져 있어야 한다.
-- =====================================================================

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE review;
TRUNCATE TABLE payment;
TRUNCATE TABLE booking_seat;
TRUNCATE TABLE showtime_seat;
TRUNCATE TABLE booking;
TRUNCATE TABLE showtime_price;
TRUNCATE TABLE showtime;
TRUNCATE TABLE performer;
TRUNCATE TABLE performance;
TRUNCATE TABLE seat;
TRUNCATE TABLE section;
TRUNCATE TABLE venue;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- 1. 공연장
-- ---------------------------------------------------------------------
INSERT INTO venue (id, name, address) VALUES
    (1, '블루문 아레나', '서울특별시 가상구 달빛로 100');

-- ---------------------------------------------------------------------
-- 2. 구역: 1층 A·B·C, 2층 D·E (모두 지정석)
--    지정석은 capacity, grade가 NULL이다 (등급은 좌석마다 정한다).
-- ---------------------------------------------------------------------
INSERT INTO section (id, venue_id, floor, name, type, capacity, grade) VALUES
    (1, 1, '1층', 'A', 'SEATED', NULL, NULL),
    (2, 1, '1층', 'B', 'SEATED', NULL, NULL),
    (3, 1, '1층', 'C', 'SEATED', NULL, NULL),
    (4, 1, '2층', 'D', 'SEATED', NULL, NULL),
    (5, 1, '2층', 'E', 'SEATED', NULL, NULL);

-- ---------------------------------------------------------------------
-- 3. 좌석: 구역마다 10열 x 20석 = 200석, 전체 1,000석
--    1,000줄을 손으로 쓰지 않고, 재귀 CTE로 1~10, 1~20 숫자표를 만들어
--    구역 x 열 x 번호를 곱(CROSS JOIN)해서 한 번에 넣는다.
--
--    등급:  1층 1~4열 VIP, 5~10열 R / 2층 1~4열 S, 5~10열 A
--    좌표:  좌석 배치도용 격자 좌표 (화면에서 크기를 곱해 그린다)
--           1층 A·B·C는 가로로 나란히, 2층 D·E는 그 아래 가운데
-- ---------------------------------------------------------------------
INSERT INTO seat (section_id, row_no, seat_no, grade, pos_x, pos_y)
WITH RECURSIVE
    row_nums (n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM row_nums WHERE n < 10),
    seat_nums (n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM seat_nums WHERE n < 20)
SELECT
    sec.id,
    r.n,
    s.n,
    CASE
        WHEN sec.floor = '1층' AND r.n <= 4 THEN 'VIP'
        WHEN sec.floor = '1층'              THEN 'R'
        WHEN r.n <= 4                       THEN 'S'
        ELSE                                     'A'
    END,
    CASE sec.name WHEN 'A' THEN 0 WHEN 'B' THEN 22 WHEN 'C' THEN 44
                  WHEN 'D' THEN 11 WHEN 'E' THEN 33 END + s.n,
    CASE sec.floor WHEN '1층' THEN 0 ELSE 13 END + r.n
FROM section sec
CROSS JOIN row_nums r
CROSS JOIN seat_nums s
WHERE sec.venue_id = 1
ORDER BY sec.id, r.n, s.n;

-- ---------------------------------------------------------------------
-- 4. 공연 (가상 아티스트)
-- ---------------------------------------------------------------------
INSERT INTO performance (id, title, genre, description, running_time, age_rating, poster_url) VALUES
    (1, 'LUMEN 2027 LIVE TOUR [Afterglow]', 'CONCERT',
        '밴드 LUMEN의 세 번째 단독 투어. 정규 3집 [Afterglow] 수록곡 전곡을 처음으로 라이브로 선보인다.',
        150, '8세 이상', '/posters/lumen-afterglow.jpg'),
    (2, 'Blue Night Tour 2027', 'CONCERT',
        '싱어송라이터 하린의 겨울 투어. 어쿠스틱 편곡으로 꾸미는 밤의 노래들.',
        120, '8세 이상', '/posters/blue-night.jpg'),
    (3, 'CORAL WAVE CONCERT', 'CONCERT',
        '4인조 그룹 CORAL의 데뷔 5주년 기념 공연. 게스트와 함께하는 특별 무대가 준비되어 있다.',
        140, '12세 이상', '/posters/coral-wave.jpg');

INSERT INTO performer (performance_id, name, role) VALUES
    (1, 'LUMEN',        'HEADLINER'),
    (1, 'Paper Moon',   'GUEST'),
    (2, '하린',          'HEADLINER'),
    (3, 'CORAL',        'HEADLINER'),
    (3, 'Echo Garden',  'GUEST'),
    (3, '윤슬',          'GUEST');

-- ---------------------------------------------------------------------
-- 5. 회차
--    예매 오픈 시각을 일부러 다르게 둔다.
--    - 공연 1, 3: 이미 오픈됨 → 바로 예매 테스트 가능
--    - 공연 2:    2027-01-05 20:00 오픈 → "아직 예매 오픈 전입니다"(B1) 테스트용
-- ---------------------------------------------------------------------
INSERT INTO showtime (id, performance_id, venue_id, show_at, booking_open_at) VALUES
    (1, 1, 1, '2027-01-16 19:00:00', '2026-12-15 20:00:00'),
    (2, 1, 1, '2027-01-17 17:00:00', '2026-12-15 20:00:00'),
    (3, 2, 1, '2027-02-13 19:00:00', '2027-01-05 20:00:00'),
    (4, 2, 1, '2027-02-14 17:00:00', '2027-01-05 20:00:00'),
    (5, 3, 1, '2027-03-20 18:00:00', '2026-12-20 20:00:00');

-- ---------------------------------------------------------------------
-- 6. 회차별 등급 가격 (원)
-- ---------------------------------------------------------------------
INSERT INTO showtime_price (showtime_id, grade, price)
SELECT st.id, g.grade,
       CASE WHEN st.performance_id = 3 THEN g.price_low ELSE g.price END
FROM showtime st
CROSS JOIN (
    SELECT 'VIP' AS grade, 165000 AS price, 132000 AS price_low
    UNION ALL SELECT 'R', 143000, 110000
    UNION ALL SELECT 'S', 121000,  88000
    UNION ALL SELECT 'A',  99000,  66000
) g;

-- ---------------------------------------------------------------------
-- 7. 회차별 좌석 상태 (방식 B: 회차 x 좌석을 미리 만들어 둔다)
--    회차 5개 x 좌석 1,000개 = 5,000행, 처음엔 모두 AVAILABLE
--    version은 낙관적 락용. 0에서 시작한다.
-- ---------------------------------------------------------------------
INSERT INTO showtime_seat (showtime_id, seat_id, status, booking_id, held_until, version)
SELECT st.id, s.id, 'AVAILABLE', NULL, NULL, 0
FROM showtime st
JOIN section sec ON sec.venue_id = st.venue_id
JOIN seat s      ON s.section_id = sec.id;
