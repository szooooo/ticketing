# Ticketing — 콘서트 좌석 예매·결제 서비스

콘서트 회차와 좌석을 골라 예매·결제하는 서비스입니다.
**같은 좌석이 중복으로 팔리지 않도록 하는 동시성 처리**를 핵심 목표로 합니다.

> 데이터베이스 수업 기말과제(공연 좌석 예매·결제 시스템, Oracle)의 설계를 바탕으로,
> 과제에서 해결하지 못한 부분을 보완하고 실제 서비스 형태로 확장했습니다.

## 기술 스택
- Backend: Java 21, Spring Boot 4, Spring Data JPA, Spring Security, JWT, MySQL
- Frontend: React, TypeScript, Vite (예정)

## 설계 문서
- [기능 목록](docs/01_기능목록.md)
- [화면 설계](docs/02_화면설계.md)
- [ERD](docs/03_ERD.md)
- [업무 규칙](docs/04_업무규칙.md)
- [API 명세](docs/05_API명세.md)
- [기술 스택·구조](docs/06_기술스택_구조.md)

## 실행 방법
1. MySQL에 `ticketing` 데이터베이스 생성
2. `backend/src/main/resources/application-local.yml.example`을 복사해 `application-local.yml`을 만들고 DB 정보 입력
3. `cd backend && ./gradlew bootRun` (처음 실행할 때 테이블이 자동으로 만들어진다)
4. 샘플 데이터 넣기 (가상 콘서트 3개, 좌석 1,000석): `cd backend && mysql -u root -p --default-character-set=utf8mb4 ticketing < db/sample-data.sql`

## 진행 상황
- [x] 설계
- [x] 0단계: 환경 구성
- [x] 1단계: 공통 (에러 처리, Swagger, CORS)
- [x] 2단계: 엔티티 + 샘플 데이터
- [x] 3단계: 회원가입·로그인 (JWT)
- [ ] 4단계: 공연 조회
- [ ] 5단계: 예매 (동시성)
- [ ] 6단계: 결제·취소·자동 만료
- [ ] 7단계: 리뷰
- [ ] 8단계: 관리자 매출
- [ ] 9단계: 프론트엔드
