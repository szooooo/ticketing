package org.mysite.ticketing.booking;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mysite.ticketing.booking.domain.Booking;
import org.mysite.ticketing.booking.domain.ShowtimeSeat;
import org.mysite.ticketing.member.domain.Member;
import org.mysite.ticketing.performance.domain.Genre;
import org.mysite.ticketing.performance.domain.Performance;
import org.mysite.ticketing.performance.domain.Showtime;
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
 * 📚 학습용: 같은 좌석을 두 사람이 "동시에" 잡으면? (실제 MySQL ticketing_test DB)
 * 두 사람 모두 "빈 좌석"을 확인한 뒤에 저장하도록 CyclicBarrier로 맞춘다 → 매번 같은 결과가 나온다.
 */
@SpringBootTest
@ActiveProfiles({"local", "concurrency"})
class ConcurrencyDemoTest {

    @Autowired TransactionTemplate tx;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;

    Long seatId;       // showtime_seat.id
    Long bookingA;
    Long bookingB;

    @BeforeEach
    void setUp() {
        // 공연장 1 · 좌석 1 · 회차 1 · 회원 2명 · 예매 2건(각자 PENDING)을 새로 만든다
        tx.executeWithoutResult(s -> {
            LocalDateTime now = LocalDateTime.now();
            Venue venue = persist(Venue.create("테스트 아레나", null));
            Section section = persist(Section.createSeated(venue, "1층", "A-" + UUID.randomUUID().toString().substring(0, 8)));
            Seat seat = persist(Seat.create(section, 1, 1, Grade.VIP, 1, 1));
            Performance performance = persist(Performance.create("동시성 테스트 공연", Genre.CONCERT, null, 120, null, null));
            Showtime showtime = persist(Showtime.create(performance, venue, now.plusDays(10), now.minusDays(1)));
            ShowtimeSeat showtimeSeat = persist(ShowtimeSeat.create(showtime, seat));
            Member a = persist(Member.create("a-" + UUID.randomUUID() + "@test.com", "x", "A", null));
            Member b = persist(Member.create("b-" + UUID.randomUUID() + "@test.com", "x", "B", null));
            seatId = showtimeSeat.getId();
            bookingA = persist(Booking.create(a, showtime, 165000, now)).getId();
            bookingB = persist(Booking.create(b, showtime, 165000, now)).getId();
        });
    }

    private <T> T persist(T entity) {
        em.persist(entity);
        return entity;
    }

    @Test
    @DisplayName("① @Version 없이 (확인 → 저장): 두 사람 모두 성공 → 같은 좌석이 두 번 팔린다 😱")
    void withoutVersion() throws Exception {
        System.out.println("\n========== ① 버전 확인 없이 ==========");
        List<String> success = race((name, bookingId, barrier) -> tx.executeWithoutResult(s -> {
            String status = jdbc.queryForObject("SELECT status FROM showtime_seat WHERE id = ?", String.class, seatId);
            log(name, "좌석 상태 확인 → " + status);
            await(barrier);                                    // 두 사람 모두 '확인'을 마칠 때까지 기다림
            if ("AVAILABLE".equals(status)) {
                jdbc.update("UPDATE showtime_seat SET status = 'HELD', booking_id = ? WHERE id = ?", bookingId, seatId);
                log(name, "빈 좌석이었으니 내 예매로 저장! ✅");
            }
        }));

        Long owner = jdbc.queryForObject("SELECT booking_id FROM showtime_seat WHERE id = ?", Long.class, seatId);
        System.out.printf("👉 성공한 사람: %s / 실제 좌석 주인: 예매 %d (%s)%n%n", success, owner, owner.equals(bookingA) ? "A" : "B");
        assertThat(success).as("둘 다 '예매 성공' 응답을 받는다").containsExactlyInAnyOrder("A", "B");
    }

    @Test
    @DisplayName("② @Version 있음 (JPA 엔티티 seat.hold): 먼저 저장한 한 명만 성공, 나머지는 실패")
    void withVersion() throws Exception {
        System.out.println("\n========== ② @Version 있음 ==========");
        List<String> success = race((name, bookingId, barrier) -> tx.executeWithoutResult(s -> {
            ShowtimeSeat seat = em.find(ShowtimeSeat.class, seatId);
            log(name, "좌석 상태 확인 → " + seat.getStatus() + " (version=" + seat.getVersion() + ")");
            await(barrier);
            seat.hold(em.find(Booking.class, bookingId), LocalDateTime.now());
            log(name, "hold() 호출 → 커밋할 때 UPDATE … WHERE id=? AND version=" + seat.getVersion());
        }));

        Long owner = jdbc.queryForObject("SELECT booking_id FROM showtime_seat WHERE id = ?", Long.class, seatId);
        Long version = jdbc.queryForObject("SELECT version FROM showtime_seat WHERE id = ?", Long.class, seatId);
        System.out.printf("👉 성공한 사람: %s / 실제 좌석 주인: 예매 %d (%s), version=%d%n%n",
                success, owner, owner.equals(bookingA) ? "A" : "B", version);
        assertThat(success).as("한 명만 성공").hasSize(1);
        assertThat(owner).isEqualTo(success.get(0).equals("A") ? bookingA : bookingB);
    }

    // ===== 두 사람(스레드)을 동시에 출발시키는 도구 =====

    interface Attempt {
        void run(String name, Long bookingId, CyclicBarrier barrier);
    }

    private List<String> race(Attempt attempt) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        List<String> success = new CopyOnWriteArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        for (String name : List.of("A", "B")) {
            Long bookingId = name.equals("A") ? bookingA : bookingB;
            pool.submit(() -> {
                try {
                    attempt.run(name, bookingId, barrier);
                    success.add(name);
                } catch (Exception e) {
                    log(name, "❌ 실패: " + e.getClass().getSimpleName());
                }
            });
        }
        pool.shutdown();
        assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        return success;
    }

    private static void await(CyclicBarrier barrier) {
        try {
            barrier.await(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static void log(String name, String message) {
        System.out.printf("  [%s] %s%n", name, message);
    }
}
