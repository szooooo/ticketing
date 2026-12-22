# ③ ERD 설계

> 기준: 데이터베이스 기말과제의 테이블 11개 → 콘서트·로그인·좌석 위치·5분 선점·스탠딩을 반영해 수정
> DB: MySQL / ORM: JPA
> 최종 수정: 2026-12-22
>
> **구현 메모 (2단계)**
> - enum 컬럼은 `@Enumerated(STRING)` + `@JdbcTypeCode(SqlTypes.VARCHAR)`로 VARCHAR에 저장한다. Hibernate 7은 MySQL에서 기본으로 `ENUM` 타입을 만드는데, 값이 늘 때마다 ALTER TABLE이 필요해서 쓰지 않는다.
> - `seat.pos_x`, `pos_y`는 `@Column(name = ...)`으로 이름을 직접 정했다. 끝 글자가 대문자인 필드(`posX`)는 자동 변환하면 `posx`가 된다.
> - 샘플 데이터: `backend/db/sample-data.sql` (공연장 1, 좌석 1,000, 공연 3, 회차 5, 회차별 좌석 5,000)

## 1. 과제 대비 바뀌는 점 요약
| 과제 | 이번 프로젝트 | 이유 |
|---|---|---|
| `members` (ID 직접 입력) | `member` + `password`, `role`, `deleted_at` | 로그인(JWT), 권한(USER/ADMIN), 소프트 삭제 |
| 복합키 (좌석, 예매좌석 등) | 모든 테이블에 **대리키 `id`** (자동 증가) + 필요한 곳에 UNIQUE | JPA에서 복합키는 다루기 번거로움. 과제의 "번호 직접 입력" 문제도 해결 |
| `seat` (공연장 + 구역 + 열 + 번호) | `section`(층·구역) 테이블 분리 + 좌석에 `pos_x`, `pos_y` | 콘서트는 층·구역 구조, 스탠딩 구역, 통로를 반영한 배치도 |
| `performer` (배우 이름) | `performer` + `role` (HEADLINER / GUEST) | 콘서트는 아티스트 + 게스트 |
| `performance` | + `description`, `poster_url` | 상세 화면, 포스터 |
| `showtime` | + `booking_open_at` | 콘서트 예매 오픈 시각 (오픈 전 예매 불가, 카운트다운) |
| `booking` 상태 3개 | 상태 4개 (`EXPIRED` 추가) + `expires_at`, `total_price` | 5분 자동 취소. 결제 금액 검증 (과제 부족한 점) |
| `booking_seat` (UNIQUE로 중복 방지) | **`showtime_seat`(회차별 좌석 재고)로 상태 관리** + `booking_seat`는 기록용 | 락 기반 동시성 처리, 취소 기록 보존 (2번 항목) |
| 좌석 가격을 예매에 저장 안 함 | 예매 좌석에 `price` 저장 | 나중에 가격이 바뀌어도 결제 당시 가격이 남도록 |

## 2. 좌석 판매 상태를 어떻게 저장할까? → **방식 B로 결정**

이 프로젝트에서 가장 중요한 설계 결정이에요. 동시성 처리 방식이 여기서 정해져요.

### 방식 A: 과제 방식 — 예매할 때 행을 "추가" (검토 후 제외)
```
booking_seat (booking_id, showtime_id, seat_id)  UNIQUE(showtime_id, seat_id)
```
- 예매하면 행을 추가하고, 이미 있으면 UNIQUE 위반으로 실패해요.
- 취소하면 행을 **삭제**해야 좌석이 풀려요.
- 장점: 테이블이 단순해요. 과제와 같아요.
- 단점:
  - 취소하면 기록이 지워져요. 누가 어떤 좌석을 샀다가 취소했는지 남지 않아요.
  - 동시성을 DB 에러(UNIQUE 위반)로만 처리하게 돼요. 락을 공부할 여지가 적어요.
  - 좌석 상태(선점 중/판매됨)를 보려면 매번 조인해서 계산해야 해요.

### 방식 B: 회차별 좌석 재고 — 미리 만들어 두고 "상태를 변경" ✅ 채택
```
showtime_seat (id, showtime_id, seat_id, status, booking_id, held_until, version)
  status: AVAILABLE(판매 가능) → HELD(선점, 5분) → SOLD(판매 완료)
                     ↖───── 취소·5분 초과 ─────┘
```
- 회차를 만들 때 그 공연장의 좌석 수만큼 행을 **미리 만들어** 둬요.
- 예매는 행을 추가하는 게 아니라 `AVAILABLE → HELD`로 **상태를 바꾸는** 거예요.
- 장점:
  - 실제 예매 시스템에서 많이 쓰는 구조예요(좌석 = 재고).
  - **행 하나를 두고 경쟁**하니까 비관적 락(`SELECT ... FOR UPDATE`), 낙관적 락(`version`)을 그대로 적용하고 비교할 수 있어요. 공부 포인트예요.
  - 좌석 배치도 조회가 단순해요. 이 회차의 `showtime_seat`만 읽으면 돼요.
  - 스탠딩(수량 차감)과 구조가 비슷해서 나중에 이어 가기 좋아요.
- 단점: 행 수가 `좌석 수 × 회차 수`만큼 생겨요. (1,000석 × 회차 10개 = 1만 행. DB 입장에선 적은 양이에요.)

> 예매 기록은 `booking_seat`에 따로 남겨요. `showtime_seat`는 "지금 상태", `booking_seat`는 "누가 무엇을 샀었는지 기록"이에요.

## 3. 테이블 목록

### 회원
**member** — 회원
| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK, 자동 증가 | |
| email | VARCHAR(100) | NOT NULL, UNIQUE | 로그인 ID |
| password | VARCHAR(255) | NOT NULL | BCrypt 암호화 |
| name | VARCHAR(30) | NOT NULL | |
| phone | VARCHAR(20) | | |
| role | VARCHAR(10) | NOT NULL | USER / ADMIN |
| created_at | DATETIME | NOT NULL | |
| updated_at | DATETIME | | BaseTimeEntity가 자동 기록 |
| deleted_at | DATETIME | | 탈퇴 시각 (소프트 삭제, NULL이면 활성) |

**refresh_token** — 로그인 유지용 토큰 (API 명세에서 추가)
| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK | |
| member_id | BIGINT | FK → member | |
| token_hash | VARCHAR(255) | NOT NULL, UNIQUE | 토큰 원문이 아니라 해시값 저장 |
| expires_at | DATETIME | NOT NULL | 14일 |
| created_at | DATETIME | NOT NULL | |
| updated_at | DATETIME | | BaseTimeEntity가 자동 기록 |

### 공연장·좌석
**venue** — 공연장
| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK | |
| name | VARCHAR(50) | NOT NULL | 예) 블루 아레나 |
| address | VARCHAR(100) | | |

**section** — 구역 (새로 추가)
| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK | |
| venue_id | BIGINT | FK → venue | |
| floor | VARCHAR(10) | NOT NULL | 예) 1층, 2층 |
| name | VARCHAR(20) | NOT NULL | 예) 플로어 A, B구역 |
| type | VARCHAR(10) | NOT NULL | SEATED(지정석) / STANDING(스탠딩) |
| capacity | INT | | 스탠딩 구역의 수용 인원 (지정석이면 NULL) |
| grade | VARCHAR(5) | | 스탠딩 구역의 등급 (지정석은 좌석마다 등급) |
| | | UNIQUE(venue_id, floor, name) | |

**seat** — 좌석 (지정석만)
| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK | |
| section_id | BIGINT | FK → section | |
| row_no | INT | NOT NULL | 열 (`row`는 MySQL 예약어라 `row_no`) |
| seat_no | INT | NOT NULL | 번호 |
| grade | VARCHAR(5) | NOT NULL | VIP / R / S / A |
| pos_x | INT | NOT NULL | 배치도 가로 위치 (통로 반영) |
| pos_y | INT | NOT NULL | 배치도 세로 위치 |
| | | UNIQUE(section_id, row_no, seat_no) | 같은 구역에 같은 좌석 번호 불가 |

### 공연·회차
**performance** — 공연
| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK | |
| title | VARCHAR(100) | NOT NULL | 예) Blue Night Tour 2027 |
| genre | VARCHAR(20) | NOT NULL | 예) 콘서트 (나중에 다른 장르 확장 대비) |
| description | TEXT | | 상세 설명 |
| running_time | INT | | 분 |
| age_rating | VARCHAR(20) | | |
| poster_url | VARCHAR(255) | | 포스터 이미지 경로 |

**performer** — 출연자
| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK | |
| performance_id | BIGINT | FK → performance | |
| name | VARCHAR(50) | NOT NULL | |
| role | VARCHAR(10) | NOT NULL | HEADLINER / GUEST |

**showtime** — 회차
| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK | |
| performance_id | BIGINT | FK → performance | |
| venue_id | BIGINT | FK → venue | |
| show_at | DATETIME | NOT NULL | 공연 일시 |
| booking_open_at | DATETIME | NOT NULL | 예매 오픈 시각. 이 시각 전에는 예매 불가 |

**showtime_price** — 회차별 등급 가격
| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK | |
| showtime_id | BIGINT | FK → showtime | |
| grade | VARCHAR(5) | NOT NULL | |
| price | INT | NOT NULL | |
| | | UNIQUE(showtime_id, grade) | |

**showtime_seat** — 회차별 좌석 상태 (방식 B, 새로 추가)
| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK | |
| showtime_id | BIGINT | FK → showtime | |
| seat_id | BIGINT | FK → seat | |
| status | VARCHAR(10) | NOT NULL | AVAILABLE / HELD / SOLD |
| booking_id | BIGINT | FK → booking, NULL 가능 | 선점·판매한 예매 |
| held_until | DATETIME | | 선점 만료 시각 (5분) |
| version | BIGINT | | 낙관적 락용 |
| | | UNIQUE(showtime_id, seat_id) | 회차당 좌석 1행 |

### 예매·결제
**booking** — 예매
| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK | |
| member_id | BIGINT | FK → member | |
| showtime_id | BIGINT | FK → showtime | |
| status | VARCHAR(10) | NOT NULL | PENDING / CONFIRMED / CANCELED / EXPIRED |
| total_price | INT | NOT NULL | 좌석 가격 합계 (결제 금액 검증용) |
| expires_at | DATETIME | NOT NULL | 결제 마감 (생성 + 5분) |
| created_at | DATETIME | NOT NULL | |
| updated_at | DATETIME | | BaseTimeEntity가 자동 기록 |
| canceled_at | DATETIME | | |

**booking_seat** — 예매에 포함된 좌석 (기록용)
| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK | |
| booking_id | BIGINT | FK → booking | |
| seat_id | BIGINT | FK → seat | |
| price | INT | NOT NULL | 예매 당시 가격 |

**payment** — 결제
| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK | |
| booking_id | BIGINT | FK → booking, UNIQUE | 예매와 1:1 (과제와 동일) |
| method | VARCHAR(10) | NOT NULL | CARD / TRANSFER / EASYPAY |
| amount | INT | NOT NULL | |
| status | VARCHAR(10) | NOT NULL | DONE / REFUNDED |
| paid_at | DATETIME | NOT NULL | |
| refunded_at | DATETIME | | |

### 리뷰
**review** — 리뷰
| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK | |
| member_id | BIGINT | FK → member | |
| performance_id | BIGINT | FK → performance | |
| rating | TINYINT | NOT NULL, 1~5 | |
| content | VARCHAR(500) | | |
| created_at | DATETIME | NOT NULL | |
| updated_at | DATETIME | | |
| | | UNIQUE(member_id, performance_id) | 공연당 리뷰 1개 (과제와 동일) |

### 스탠딩 (추가 단계, 테이블 구조만 미리 고려)
**showtime_standing_stock** — 회차별 스탠딩 남은 수량
| 컬럼 | 타입 | 제약 | 설명 |
|---|---|---|---|
| id | BIGINT | PK | |
| showtime_id | BIGINT | FK → showtime | |
| section_id | BIGINT | FK → section (STANDING) | |
| remaining | INT | NOT NULL | 남은 수량 (동시성: 재고 차감) |
| version | BIGINT | | |

## 4. 관계도
```mermaid
erDiagram
    MEMBER ||--o{ BOOKING : "예매한다"
    MEMBER ||--o{ REVIEW : "작성한다"
    MEMBER ||--o{ REFRESH_TOKEN : "로그인 유지"
    VENUE ||--|{ SECTION : "가진다"
    SECTION ||--o{ SEAT : "가진다"
    VENUE ||--o{ SHOWTIME : "열린다"
    PERFORMANCE ||--o{ SHOWTIME : "상연된다"
    PERFORMANCE ||--|{ PERFORMER : "출연한다"
    PERFORMANCE ||--o{ REVIEW : "받는다"
    SHOWTIME ||--|{ SHOWTIME_PRICE : "등급별 가격"
    SHOWTIME ||--|{ SHOWTIME_SEAT : "회차별 좌석"
    SEAT ||--o{ SHOWTIME_SEAT : ""
    SHOWTIME ||--o{ BOOKING : "대상"
    BOOKING ||--|{ BOOKING_SEAT : "포함한다"
    SEAT ||--o{ BOOKING_SEAT : ""
    BOOKING |o--o| SHOWTIME_SEAT : "선점·판매"
    BOOKING ||--o| PAYMENT : "결제"
    SHOWTIME ||--o{ SHOWTIME_STANDING_STOCK : "스탠딩 재고 (추가)"
    SECTION ||--o{ SHOWTIME_STANDING_STOCK : ""
```

## 5. 과제의 "부족한 점"이 어떻게 해결되나
| 과제 부족한 점 | 해결 |
|---|---|
| 예매당 좌석 수 제한(1~4석) 못 함 | Service에서 검증 |
| 결제 금액 = 좌석 가격 합계 검증 못 함 | `booking.total_price` 저장 + 결제 시 Service에서 비교 |
| booking_seat 회차 = booking 회차 검증 못 함 | `showtime_seat`가 회차별로 존재해서, 예매 회차의 `showtime_seat`만 선점 가능 |
| 번호 직접 입력 | 자동 증가 ID |
| 샘플 데이터 적음 | 가상 콘서트 샘플 데이터를 넉넉히 생성 |
