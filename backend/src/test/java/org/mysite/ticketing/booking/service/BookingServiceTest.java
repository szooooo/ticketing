package org.mysite.ticketing.booking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntFunction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mysite.ticketing.booking.domain.BookingStatus;
import org.mysite.ticketing.booking.domain.ShowtimeSeat;
import org.mysite.ticketing.booking.dto.BookingRequest;
import org.mysite.ticketing.booking.dto.BookingResponse;
import org.mysite.ticketing.global.error.BusinessException;
import org.mysite.ticketing.global.error.ErrorCode;
import org.mysite.ticketing.member.domain.Member;
import org.mysite.ticketing.performance.domain.Genre;
import org.mysite.ticketing.performance.domain.Performance;
import org.mysite.ticketing.performance.domain.Showtime;
import org.mysite.ticketing.performance.domain.ShowtimePrice;
import org.mysite.ticketing.venue.domain.Grade;
import org.mysite.ticketing.venue.domain.Seat;
import org.mysite.ticketing.venue.domain.Section;
import org.mysite.ticketing.venue.domain.Venue;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * K1 예매 테스트 (실제 MySQL ticketing_test).
 * 테스트마다 공연장·좌석 6개·회차를 새로 만든다: 좌석 1~3 VIP(165,000), 4~6 R(143,000)
 */
@SpringBootTest
@ActiveProfiles({"local", "concurrency"})
class BookingServiceTest {

    @Autowired BookingService bookingService;
    @Autowired TransactionTemplate tx;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;

    Long showtimeId;
    List<Long> seat = new ArrayList<>();   // seat.get(0) = 1번 좌석의 id
    Long memberA;
    Long memberB;

    @BeforeEach
    void setUp() {
        showtimeId = createShowtime(LocalDateTime.now().plusDays(10), LocalDateTime.now().minusDays(1));
        memberA = createMember();
        memberB = createMember();
    }

    // ===== 성공 =====

    @Test
    @DisplayName("성공: PENDING, 금액은 서버가 계산(B8), 좌석은 HELD, 5분 뒤 만료")
    void success() {
        BookingResponse res = book(memberA, List.of(seat.get(3), seat.get(0)));

        assertThat(res.status()).isEqualTo(BookingStatus.PENDING);
        assertThat(res.totalPrice()).isEqualTo(165000 + 143000);
        assertThat(res.expiresAt()).isBetween(LocalDateTime.now().plusMinutes(4), LocalDateTime.now().plusMinutes(5));
        assertThat(res.seats()).extracting("label").containsExactly("1층 T구역 1열 1번", "1층 T구역 1열 4번");
        assertThat(statusOf(seat.get(0))).isEqualTo("HELD");
        assertThat(statusOf(seat.get(3))).isEqualTo("HELD");
        assertThat(statusOf(seat.get(1))).isEqualTo("AVAILABLE");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM booking_seat WHERE booking_id = ?", Long.class, res.bookingId()))
                .isEqualTo(2);
    }

    @Test
    @DisplayName("E2: 5분이 지난 HELD 좌석은 다른 사람이 예매할 수 있다")
    void expiredHeldSeatCanBeBooked() {
        BookingResponse first = book(memberA, List.of(seat.get(0)));
        expire(first.bookingId());                         // A가 결제 안 하고 시간이 지났다고 치기

        BookingResponse second = book(memberB, List.of(seat.get(0)));

        assertThat(ownerOf(seat.get(0))).isEqualTo(second.bookingId());
    }

    // ===== 실패: 명세의 검사 순서대로 =====

    @Nested
    @DisplayName("실패")
    class Fail {

        @Test
        @DisplayName("[1] B3: 0석, 5석 → INVALID_SEAT_COUNT")
        void seatCount() {
            assertError(() -> book(memberA, List.of()), ErrorCode.INVALID_SEAT_COUNT);
            assertError(() -> book(memberA, seat.subList(0, 5)), ErrorCode.INVALID_SEAT_COUNT);
        }

        @Test
        @DisplayName("없는 회차 → NOT_FOUND")
        void showtimeNotFound() {
            assertError(() -> bookingService.book(memberA, new BookingRequest(999_999L, List.of(seat.get(0)))),
                    ErrorCode.NOT_FOUND);
        }

        @Test
        @DisplayName("[2] B1: 예매 오픈 1분 전 → BOOKING_NOT_OPEN")
        void notOpen() {
            showtimeId = createShowtime(LocalDateTime.now().plusDays(10), LocalDateTime.now().plusMinutes(1));
            assertError(() -> book(memberA, List.of(seat.get(0))), ErrorCode.BOOKING_NOT_OPEN);
        }

        @Test
        @DisplayName("[2] B2: 공연 59분 전 → BOOKING_CLOSED (1시간 전 마감)")
        void closed() {
            showtimeId = createShowtime(LocalDateTime.now().plusMinutes(59), LocalDateTime.now().minusDays(1));
            assertError(() -> book(memberA, List.of(seat.get(0))), ErrorCode.BOOKING_CLOSED);
        }

        @Test
        @DisplayName("[3] B7: 같은 회차에 결제 대기 예매가 있으면 → PENDING_BOOKING_EXISTS")
        void pendingExists() {
            book(memberA, List.of(seat.get(0)));
            assertError(() -> book(memberA, List.of(seat.get(1))), ErrorCode.PENDING_BOOKING_EXISTS);
        }

        @Test
        @DisplayName("[4] B4: 이미 3석 결제 완료 + 2석 더 → SEAT_LIMIT_EXCEEDED (1석 더는 성공)")
        void seatLimit() {
            BookingResponse first = book(memberA, seat.subList(0, 3));
            jdbc.update("UPDATE booking SET status = 'CONFIRMED' WHERE id = ?", first.bookingId());

            assertError(() -> book(memberA, seat.subList(3, 5)), ErrorCode.SEAT_LIMIT_EXCEEDED);
            assertThat(book(memberA, List.of(seat.get(3))).status()).isEqualTo(BookingStatus.PENDING);
        }

        @Test
        @DisplayName("[5] B5: 다른 회차의 좌석, 같은 좌석 두 번 → INVALID_SEAT")
        void invalidSeat() {
            List<Long> mine = seat;
            Long myShowtime = showtimeId;
            createShowtime(LocalDateTime.now().plusDays(10), LocalDateTime.now().minusDays(1));   // 다른 공연장·좌석
            Long otherSeat = seat.get(0);
            showtimeId = myShowtime;

            assertError(() -> book(memberA, List.of(mine.get(0), otherSeat)), ErrorCode.INVALID_SEAT);
            assertError(() -> book(memberA, List.of(mine.get(0), mine.get(0))), ErrorCode.INVALID_SEAT);
        }

        @Test
        @DisplayName("[6] B6: 하나라도 선택됐으면 전체 실패 + 어떤 좌석인지 알려 준다")
        void alreadyTaken() {
            book(memberA, List.of(seat.get(1)));

            assertThatThrownBy(() -> book(memberB, List.of(seat.get(0), seat.get(1))))
                    .isInstanceOfSatisfying(BusinessException.class, e -> {
                        assertThat(e.getErrorCode()).isEqualTo(ErrorCode.SEAT_ALREADY_TAKEN);
                        assertThat(e.getDetails()).isEqualTo(Map.of("seatIds", List.of(seat.get(1))));
                    });
            assertThat(statusOf(seat.get(0))).as("일부만 예매되면 안 된다").isEqualTo("AVAILABLE");
        }
    }

    // ===== 동시성 🔥 =====

    @Nested
    @DisplayName("동시성")
    class Concurrency {

        @Test
        @DisplayName("100명이 같은 좌석을 동시에 → 1명만 성공, 99명 SEAT_ALREADY_TAKEN")
        void hundredPeopleOneSeat() throws Exception {
            List<Long> members = new ArrayList<>();
            for (int i = 0; i < 100; i++) members.add(createMember());

            Map<String, AtomicInteger> result = race(members, i -> List.of(seat.get(0)));

            System.out.println("👉 100명 → " + result);
            assertThat(result.get("성공")).hasValue(1);
            assertThat(result.get(ErrorCode.SEAT_ALREADY_TAKEN.name())).hasValue(99);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM booking_seat WHERE seat_id = ?", Long.class, seat.get(0)))
                    .as("좌석 기록도 1건만").isEqualTo(1);
        }

        @Test
        @DisplayName("데드락 없음: 50명이 [1,2]와 [2,1] 순서를 섞어서 동시에 → 1명만 성공")
        void noDeadlock() throws Exception {
            List<Long> members = new ArrayList<>();
            for (int i = 0; i < 50; i++) members.add(createMember());

            Map<String, AtomicInteger> result = race(members,
                    i -> i % 2 == 0 ? List.of(seat.get(0), seat.get(1)) : List.of(seat.get(1), seat.get(0)));

            System.out.println("👉 50명 (순서 섞음) → " + result);
            assertThat(result.get("성공")).hasValue(1);
            assertThat(result.get(ErrorCode.SEAT_ALREADY_TAKEN.name())).hasValue(49);
            assertThat(ownerOf(seat.get(0))).isEqualTo(ownerOf(seat.get(1)));
        }

        /** members[i]가 seatsOf(i)를 '동시에' 예매. 결과: {"성공": n, "SEAT_ALREADY_TAKEN": m, …} */
        private Map<String, AtomicInteger> race(List<Long> members, IntFunction<List<Long>> seatsOf) throws Exception {
            Map<String, AtomicInteger> result = new ConcurrentHashMap<>();
            result.put("성공", new AtomicInteger());
            CountDownLatch start = new CountDownLatch(1);
            ExecutorService pool = Executors.newFixedThreadPool(32);
            for (int i = 0; i < members.size(); i++) {
                int idx = i;
                pool.submit(() -> {
                    try {
                        start.await();                                 // 출발 신호까지 대기
                        book(members.get(idx), seatsOf.apply(idx));
                        result.get("성공").incrementAndGet();
                    } catch (BusinessException e) {
                        result.computeIfAbsent(e.getErrorCode().name(), k -> new AtomicInteger()).incrementAndGet();
                    } catch (Exception e) {
                        result.computeIfAbsent(e.getClass().getSimpleName(), k -> new AtomicInteger()).incrementAndGet();
                    }
                });
            }
            start.countDown();                                         // 땅!
            pool.shutdown();
            assertThat(pool.awaitTermination(60, TimeUnit.SECONDS)).isTrue();
            return result;
        }
    }

    // ===== 도구 =====

    private BookingResponse book(Long memberId, List<Long> seatIds) {
        return bookingService.book(memberId, new BookingRequest(showtimeId, seatIds));
    }

    private static void assertError(Runnable call, ErrorCode code) {
        assertThatThrownBy(call::run).isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(code);
    }

    private String statusOf(Long seatId) {
        return jdbc.queryForObject("SELECT status FROM showtime_seat WHERE showtime_id = ? AND seat_id = ?",
                String.class, showtimeId, seatId);
    }

    private Long ownerOf(Long seatId) {
        return jdbc.queryForObject("SELECT booking_id FROM showtime_seat WHERE showtime_id = ? AND seat_id = ?",
                Long.class, showtimeId, seatId);
    }

    private void expire(Long bookingId) {
        LocalDateTime past = LocalDateTime.now().minusMinutes(1);
        jdbc.update("UPDATE booking SET expires_at = ? WHERE id = ?", past, bookingId);
        jdbc.update("UPDATE showtime_seat SET held_until = ? WHERE booking_id = ?", past, bookingId);
    }

    private Long createMember() {
        return tx.execute(s -> {
            Member m = Member.create(UUID.randomUUID() + "@test.com", "x", "테스터", null);
            em.persist(m);
            return m.getId();
        });
    }

    /** 공연장 + 좌석 6개 + 회차 + 가격 + 회차 좌석. this.seat를 새 좌석 id로 바꾼다 */
    private Long createShowtime(LocalDateTime showAt, LocalDateTime bookingOpenAt) {
        return tx.execute(s -> {
            Venue venue = Venue.create("테스트 아레나", null);
            em.persist(venue);
            Section section = Section.createSeated(venue, "1층", "T");
            em.persist(section);
            Performance performance = Performance.create("예매 테스트 공연", Genre.CONCERT, null, 120, null, null);
            em.persist(performance);
            Showtime showtime = Showtime.create(performance, venue, showAt, bookingOpenAt);
            em.persist(showtime);
            em.persist(ShowtimePrice.create(showtime, Grade.VIP, 165000));
            em.persist(ShowtimePrice.create(showtime, Grade.R, 143000));

            List<Long> ids = new ArrayList<>();
            for (int no = 1; no <= 6; no++) {
                Seat st = Seat.create(section, 1, no, no <= 3 ? Grade.VIP : Grade.R, no, 1);
                em.persist(st);
                em.persist(ShowtimeSeat.create(showtime, st));
                ids.add(st.getId());
            }
            seat = Collections.unmodifiableList(ids);
            return showtime.getId();
        });
    }
}
