# ⑤ API 명세

> 프론트(React)와 백엔드(Spring)의 약속. 프론트 코드를 만들 때 이 문서를 기준으로 한다.
> 최종 수정: 2026-12-19

## 1. 설계 원칙 (REST)
| 원칙 | 예시 |
|---|---|
| URL은 **명사(자원)**, 동작은 **HTTP 메서드**로 | `POST /api/bookings` (O) / `POST /api/createBooking` (X) |
| 목록은 복수형 | `/api/performances`, `/api/bookings` |
| 하위 자원은 경로로 | `/api/showtimes/{id}/seats` = 회차 {id}의 좌석들 |
| 조회 조건은 쿼리 파라미터로 | `/api/performances?keyword=블루&page=0` |
| 결과는 **HTTP 상태 코드**로 구분 | 성공 200/201, 잘못된 요청 400, 로그인 필요 401, 권한 없음 403, 없음 404, 충돌 409 |

| HTTP 메서드 | 의미 |
|---|---|
| GET | 조회 (데이터를 바꾸지 않음) |
| POST | 생성 / 처리 (예매, 결제) |
| PATCH | 일부 수정 |
| DELETE | 삭제 |

## 2. 공통 규칙

### 2-1. 기본 주소
- 백엔드: `http://localhost:8080/api`
- 프론트: `http://localhost:5173` (CORS 허용 필요)

### 2-2. 인증
- 로그인하면 **Access Token**(JWT)을 받는다.
- 로그인이 필요한 API는 요청 헤더에 담아 보낸다.
  ```
  Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
  ```
- 토큰 방식: **Access Token + Refresh Token** ✅
  | 토큰 | 유효시간 | 저장 위치 | 용도 |
  |---|---|---|---|
  | Access Token | 30분 | 프론트 메모리 (React 상태) | API 요청 시 `Authorization` 헤더 |
  | Refresh Token | 14일 | **httpOnly 쿠키** (JavaScript로 읽을 수 없음) | Access Token 재발급 (A4) |
- 흐름
  1. 로그인(A2) → 응답 본문으로 Access Token, `Set-Cookie`로 Refresh Token
  2. API 요청 → 401 `INVALID_TOKEN`이면 프론트가 자동으로 재발급(A4) 요청 → 새 Access Token으로 원래 요청 재시도
  3. 새로고침으로 메모리가 비면 → 재발급(A4)으로 로그인 상태 복구
  4. 로그아웃(A3) → 서버에서 Refresh Token 무효화 + 쿠키 삭제
- Refresh Token은 서버(DB)에 저장해 로그아웃·강제 만료가 가능하게 한다 → `refresh_token` 테이블 (ERD에 추가)

### 2-3. 응답 형식
**성공**: 데이터를 그대로 보낸다.
```json
{ "id": 1, "title": "Blue Night Tour 2027" }
```
**실패**: 항상 같은 모양으로 보낸다.
```json
{
  "status": 409,
  "code": "SEAT_ALREADY_TAKEN",
  "message": "이미 선택된 좌석입니다.",
  "details": { "seatIds": [101, 102] }
}
```
- `code`: 프론트가 분기 처리할 때 쓰는 고정 문자열
- `message`: 사용자에게 그대로 보여 줄 수 있는 문장
- `details`: 추가 정보 (없으면 생략)

### 2-4. 목록 페이지네이션
```
GET /api/performances?page=0&size=12
```
```json
{
  "content": [ ... ],
  "page": 0,
  "size": 12,
  "totalElements": 37,
  "totalPages": 4
}
```

### 2-5. 날짜·시간
- 형식: `2027-01-15T19:30:00` (한국 시간 기준)

## 3. 에러 코드
| 상태 | code | message | 관련 규칙 |
|---|---|---|---|
| 400 | INVALID_INPUT | 입력값이 올바르지 않습니다. | 공통 검증 |
| 401 | UNAUTHORIZED | 로그인이 필요합니다. | |
| 401 | INVALID_TOKEN | 로그인 정보가 만료되었습니다. 다시 로그인해 주세요. | |
| 401 | LOGIN_FAILED | 이메일 또는 비밀번호가 올바르지 않습니다. | |
| 403 | FORBIDDEN | 권한이 없습니다. | P1, C1, R4 |
| 404 | NOT_FOUND | 요청한 정보를 찾을 수 없습니다. | |
| 409 | DUPLICATE_EMAIL | 이미 가입된 이메일입니다. | M1 |
| 400 | BOOKING_NOT_OPEN | 아직 예매 오픈 전입니다. | B1 |
| 400 | BOOKING_CLOSED | 예매가 마감되었습니다. | B2 |
| 400 | INVALID_SEAT_COUNT | 좌석은 1~4석까지 선택할 수 있습니다. | B3 |
| 400 | SEAT_LIMIT_EXCEEDED | 1인당 최대 4석까지 예매할 수 있습니다. | B4 |
| 400 | INVALID_SEAT | 선택할 수 없는 좌석입니다. | B5 |
| 409 | SEAT_ALREADY_TAKEN | 이미 선택된 좌석입니다. | B6 |
| 409 | PENDING_BOOKING_EXISTS | 결제 대기 중인 예매가 있습니다. | B7 |
| 400 | INVALID_BOOKING_STATUS | 처리할 수 없는 예매 상태입니다. | P2, C2 |
| 400 | PAYMENT_EXPIRED | 결제 시간이 초과되었습니다. | P3 |
| 400 | INVALID_PAYMENT_AMOUNT | 결제 금액이 올바르지 않습니다. | P4 |
| 409 | ALREADY_PAID | 이미 결제된 예매입니다. | P5 |
| 400 | CANCEL_PERIOD_OVER | 취소 가능 기간이 지났습니다. | C3 |
| 400 | REVIEW_NOT_ALLOWED | 관람한 공연만 리뷰를 작성할 수 있습니다. | R1 |
| 409 | REVIEW_ALREADY_EXISTS | 이미 리뷰를 작성했습니다. | R2 |

## 4. API 목록
권한: 🌐 누구나 / 🔑 회원 / 👑 관리자

| # | 메서드 | URL | 설명 | 권한 | 화면 |
|---|---|---|---|---|---|
| **인증** |||||
| A1 | POST | `/api/auth/signup` | 회원가입 | 🌐 | S04 |
| A2 | POST | `/api/auth/login` | 로그인 (토큰 발급) | 🌐 | S03 |
| A3 | POST | `/api/auth/logout` | 로그아웃 (Refresh Token 쿠키만으로 처리. Access Token이 만료돼도 로그아웃 가능) | 🌐 | 공통 |
| A4 | POST | `/api/auth/refresh` | Access Token 재발급 (Refresh Token 쿠키 사용) | 🌐 | 공통 |
| A5 | GET | `/api/members/me` | 내 정보 (상단 메뉴 이름 표시) | 🔑 | 공통 |
| **공연** |||||
| F1 | GET | `/api/performances` | 공연 목록 (검색·필터·페이지) | 🌐 | S01 |
| F2 | GET | `/api/performances/{id}` | 공연 상세 (아티스트, 회차 목록 + 등급별 잔여석, 평점) | 🌐 | S02 |
| F3 | GET | `/api/showtimes/{id}/seats` | 회차 좌석 배치도 + 상태 + 등급별 가격 | 🔑 | S05 |
| **예매·결제** |||||
| K1 | POST | `/api/bookings` | 예매 (좌석 선점, 5분) | 🔑 | S05 |
| K2 | GET | `/api/bookings/{id}` | 예매 상세 (결제·완료 화면) | 🔑 본인 | S06, S07 |
| K3 | GET | `/api/bookings/me` | 내 예매 목록 | 🔑 | S08 |
| K4 | POST | `/api/bookings/{id}/payment` | 결제 | 🔑 본인 | S06 |
| K5 | POST | `/api/bookings/{id}/cancel` | 예매 취소 (환불) | 🔑 본인 | S08 |
| **리뷰** |||||
| R1 | GET | `/api/performances/{id}/reviews` | 공연 리뷰 목록 | 🌐 | S02 |
| R2 | POST | `/api/performances/{id}/reviews` | 리뷰 작성 | 🔑 | S09 |
| R3 | PATCH | `/api/reviews/{id}` | 리뷰 수정 | 🔑 본인 | S09 |
| R4 | DELETE | `/api/reviews/{id}` | 리뷰 삭제 | 🔑 본인 | S09 |
| **관리자** |||||
| M1 | GET | `/api/admin/sales` | 공연별 매출·예매 건수 | 👑 | S11 |

> 예매 취소를 `DELETE /api/bookings/{id}`가 아니라 `POST .../cancel`로 한 이유: 예매를 **삭제하는 게 아니라 상태를 CANCELED로 바꾸고 환불까지 처리하는 "동작"**이기 때문. 기록은 남는다.

## 5. 주요 API 상세

### A1. 회원가입 `POST /api/auth/signup`
요청
```json
{ "email": "user@test.com", "password": "abcd1234", "name": "홍길동", "phone": "010-1234-5678" }
```
응답 `201 Created`
```json
{ "id": 1, "email": "user@test.com", "name": "홍길동" }
```
실패: `INVALID_INPUT`(비밀번호 규칙 M2 등), `DUPLICATE_EMAIL`

### A2. 로그인 `POST /api/auth/login`
요청
```json
{ "email": "user@test.com", "password": "abcd1234" }
```
응답 `200 OK`
```json
{ "accessToken": "eyJ...", "member": { "id": 1, "name": "홍길동", "role": "USER" } }
```
Refresh Token은 `Set-Cookie: refreshToken=...; HttpOnly; Path=/api/auth; Max-Age=1209600`로 전달
실패: `LOGIN_FAILED`

### A3. 로그아웃 `POST /api/auth/logout`
요청: 본문 없음. Refresh Token 쿠키만 사용 (Access Token 불필요)
응답 `204 No Content` + `Set-Cookie: refreshToken=; Path=/api/auth; Max-Age=0` (쿠키 삭제)
- DB의 Refresh Token을 삭제한다. 쿠키가 없거나 이미 지워진 토큰이어도 204 (두 번 눌러도 같은 결과)

### A4. Access Token 재발급 `POST /api/auth/refresh`
요청: 본문 없음. Refresh Token 쿠키 사용
응답 `200 OK`: 로그인(A2)과 같은 본문 + 새 Refresh Token 쿠키
- **회전**: 쓴 Refresh Token은 DB에서 삭제하고 새로 발급한다 → 같은 쿠키로 두 번 재발급할 수 없다
- 새로고침 후 로그인 상태 복구에도 쓴다 (응답에 회원 이름이 있으므로)
실패: `INVALID_TOKEN` (쿠키 없음, DB에 없음, 만료, 탈퇴 회원)

### A5. 내 정보 `GET /api/members/me`
요청 헤더: `Authorization: Bearer {accessToken}`
응답 `200 OK`
```json
{ "id": 1, "email": "user@test.com", "name": "홍길동", "phone": "010-1234-5678", "role": "USER" }
```
- 회원 id는 요청이 아니라 **토큰에서** 꺼낸다 (남의 id로 바꿔 조회 불가)
실패: `UNAUTHORIZED` (토큰 없음), `INVALID_TOKEN` (토큰은 유효하지만 탈퇴·삭제된 회원)

### F1. 공연 목록 `GET /api/performances`
| 파라미터 | 필수 | 설명 |
|---|---|---|
| keyword | | 제목·아티스트 검색 |
| genre | | 장르 (지금은 콘서트만) |
| page, size | | 기본 0, 12 |

응답 `200 OK` (페이지 형식)
```json
{
  "content": [
    {
      "id": 1,
      "title": "Blue Night Tour 2027",
      "headliner": "BLUE NIGHT",
      "posterUrl": "/posters/1.jpg",
      "venueName": "블루 아레나",
      "startDate": "2027-01-15",
      "endDate": "2027-01-17",
      "averageRating": 4.5
    }
  ],
  "page": 0, "size": 12, "totalElements": 1, "totalPages": 1
}
```

### F2. 공연 상세 `GET /api/performances/{id}`
응답 `200 OK`
```json
{
  "id": 1,
  "title": "Blue Night Tour 2027",
  "description": "...",
  "runningTime": 150,
  "ageRating": "8세 이상",
  "posterUrl": "/posters/1.jpg",
  "performers": [
    { "name": "BLUE NIGHT", "role": "HEADLINER" },
    { "name": "Sunny Day", "role": "GUEST" }
  ],
  "averageRating": 4.5,
  "reviewCount": 12,
  "showtimes": [
    {
      "id": 1001,
      "showAt": "2027-01-15T19:30:00",
      "bookingOpenAt": "2026-12-20T20:00:00",
      "venueName": "블루 아레나",
      "remainingSeats": [
        { "grade": "VIP", "price": 165000, "remaining": 12 },
        { "grade": "R",   "price": 143000, "remaining": 80 }
      ]
    }
  ]
}
```
> 프론트는 `bookingOpenAt`과 현재 시각을 비교해 카운트다운·버튼 비활성화를 한다. 단, 실제로 막는 건 서버(B1).

### F3. 회차 좌석 `GET /api/showtimes/{id}/seats`
응답 `200 OK`
```json
{
  "showtimeId": 1001,
  "prices": [ { "grade": "VIP", "price": 165000 }, { "grade": "R", "price": 143000 } ],
  "sections": [
    {
      "id": 10, "floor": "1층", "name": "플로어 A", "type": "SEATED",
      "seats": [
        { "id": 101, "rowNo": 1, "seatNo": 1, "grade": "VIP", "posX": 1, "posY": 1, "status": "AVAILABLE" },
        { "id": 102, "rowNo": 1, "seatNo": 2, "grade": "VIP", "posX": 2, "posY": 1, "status": "SOLD" }
      ]
    }
  ]
}
```
- `status`는 화면용으로 `AVAILABLE` / `SOLD` 두 가지만 보낸다. (HELD도 다른 사람에게는 "선택 불가"이므로 SOLD로 보여 줌. 5분 지난 HELD는 AVAILABLE — 규칙 E2)

### K1. 예매 `POST /api/bookings` ⭐ 핵심
요청
```json
{ "showtimeId": 1001, "seatIds": [101, 103] }
```
응답 `201 Created`
```json
{
  "bookingId": 5001,
  "status": "PENDING",
  "totalPrice": 330000,
  "expiresAt": "2027-01-10T20:05:00",
  "seats": [
    { "seatId": 101, "label": "1층 플로어 A 1열 1번", "grade": "VIP", "price": 165000 },
    { "seatId": 103, "label": "1층 플로어 A 1열 3번", "grade": "VIP", "price": 165000 }
  ]
}
```
- 금액은 **서버가 계산**한다 (B8). 요청에 금액을 받지 않는다.

실패 (검사 순서대로)
| 순서 | code | 규칙 |
|---|---|---|
| 1 | INVALID_SEAT_COUNT | B3 |
| 2 | BOOKING_NOT_OPEN / BOOKING_CLOSED | B1, B2 |
| 3 | PENDING_BOOKING_EXISTS | B7 |
| 4 | SEAT_LIMIT_EXCEEDED | B4 |
| 5 | INVALID_SEAT | B5 |
| 6 | SEAT_ALREADY_TAKEN (+ `details.seatIds`) | B6 — 동시성 처리 지점 |

### K4. 결제 `POST /api/bookings/{id}/payment`
요청
```json
{ "method": "CARD", "amount": 330000 }
```
응답 `200 OK`
```json
{ "bookingId": 5001, "status": "CONFIRMED", "paymentId": 7001, "paidAt": "2027-01-10T20:03:12" }
```
실패: `FORBIDDEN`(P1), `INVALID_BOOKING_STATUS`(P2), `PAYMENT_EXPIRED`(P3), `INVALID_PAYMENT_AMOUNT`(P4), `ALREADY_PAID`(P5)

### K5. 예매 취소 `POST /api/bookings/{id}/cancel`
요청 본문 없음
응답 `200 OK`
```json
{ "bookingId": 5001, "status": "CANCELED", "refundAmount": 330000 }
```
실패: `FORBIDDEN`(C1), `INVALID_BOOKING_STATUS`(C2), `CANCEL_PERIOD_OVER`(C3)

### K3. 내 예매 목록 `GET /api/bookings/me`
| 파라미터 | 설명 |
|---|---|
| status | 선택. PENDING / CONFIRMED / CANCELED / EXPIRED |
| page, size | |

응답: 페이지 형식, 항목마다 공연명·포스터·회차 일시·좌석·금액·상태·`expiresAt`(PENDING일 때 남은 시간 표시)·`canCancel`·`canReview`

### R2. 리뷰 작성 `POST /api/performances/{id}/reviews`
요청
```json
{ "rating": 5, "content": "최고의 공연!" }
```
응답 `201 Created`
실패: `REVIEW_NOT_ALLOWED`(R1), `REVIEW_ALREADY_EXISTS`(R2), `INVALID_INPUT`(R3)

### M1. 매출 `GET /api/admin/sales`
응답 `200 OK`
```json
[
  { "performanceId": 1, "title": "Blue Night Tour 2027", "confirmedBookings": 42, "totalSales": 6300000 }
]
```
실패: `FORBIDDEN` (USER가 호출)
