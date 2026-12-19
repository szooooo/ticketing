# Ticketing — 콘서트 좌석 예매·결제 서비스

데이터베이스 기말과제(공연 좌석 예매·결제 시스템)를 실제 서비스 형태로 확장하는 포트폴리오 + 학습용 프로젝트.
핵심은 **같은 좌석이 중복으로 팔리지 않게 하는 동시성 처리**.

## 설계 문서 (작업 전에 관련 문서를 먼저 읽을 것)
| 문서 | 내용 |
|---|---|
| `docs/01_기능목록.md` | 기능과 우선순위 (MVP / 추가 / 제외) |
| `docs/02_화면설계.md` | 화면 목록 S01~S13, 화면 흐름 |
| `docs/03_ERD.md` | 테이블 정의 (회차별 좌석 재고 `showtime_seat` 방식) |
| `docs/04_업무규칙.md` | 상태 흐름, 규칙 번호 (B1~B8, P1~P5, E1~E2, C1~C6, R1~R4, M1~M5) |
| `docs/05_API명세.md` | API 목록, 요청·응답, 에러 코드, 인증 방식 |
| `docs/06_기술스택_구조.md` | 기술 스택, 패키지 구조, 코드·Git 규칙, 구현 순서 |

설계와 다르게 구현해야 할 때는 코드만 바꾸지 말고 해당 문서도 함께 고친다.

## 구성
- `backend/` — Spring Boot 4.0.10, Java 21, JPA, MySQL, Spring Security + JWT(jjwt), springdoc
- `frontend/` — React + TypeScript + Vite (아직 없음, 9단계에서 생성)
- 실행: `cd backend && ./gradlew bootRun` → `http://localhost:8080`
- 로컬 설정: `backend/src/main/resources/application-local.yml` (git 제외, 예시는 `application-local.yml.example`)

## 백엔드 규칙
- 패키지는 **도메인별**: `org.mysite.ticketing.{member, venue, performance, booking, payment, review, admin, global}`, 각 도메인 안에 `controller/ service/ repository/ domain/ dto/`
- Controller는 요청·응답과 `@Valid`만. 업무 규칙과 `@Transactional`은 Service에.
- 엔티티에 `@Setter` 금지. 상태 변경은 의미 있는 메서드로 (`seat.hold(booking)`, `booking.confirm()`).
- 엔티티를 API 응답으로 그대로 반환하지 않는다. DTO로 변환.
- 연관관계는 `FetchType.LAZY`, 필요한 곳만 fetch join. enum은 `EnumType.STRING`.
- 에러는 `BusinessException(ErrorCode.XXX)`로 던지고, 응답 형식과 코드 목록은 `docs/05_API명세.md` 3장을 따른다.
- 금액은 항상 서버에서 계산한다. 클라이언트가 보낸 금액·상태를 믿지 않는다.
- 동시성·락 관련 테스트는 H2가 아니라 실제 MySQL(`ticketing_test`)로 한다.
- 비밀번호, JWT 키 같은 비밀 값은 `application-local.yml`에만 둔다.

## Git
- 브랜치: `main`, 기능마다 `feature/이름`
- 커밋 메시지: `feat:` `fix:` `refactor:` `test:` `docs:` `chore:` + 한국어 설명

## AI와 작업하는 방식
- 사용자는 학습이 목적이다. 코드를 쓰기 전에 **왜 이렇게 하는지**를 먼저 설명하고, 핵심 부분(예매·동시성·JWT)은 사용자가 먼저 짜 보고 리뷰받는 방식을 우선한다.
- 프론트엔드 코드는 AI가 주로 작성한다. 단, `docs/05_API명세.md`를 기준으로 맞춘다.
- 답변은 한국어로 한다.
