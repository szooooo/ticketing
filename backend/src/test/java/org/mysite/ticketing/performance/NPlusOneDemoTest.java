package org.mysite.ticketing.performance;

import static org.assertj.core.api.Assumptions.assumeThat;

import jakarta.persistence.EntityManager;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mysite.ticketing.performance.domain.Showtime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * 📚 학습용: N+1 문제 체험 (local DB의 샘플 데이터 사용, 읽기만 함)
 * 샘플 데이터(db/sample-data.sql)가 없으면 건너뛴다.
 */
@SpringBootTest(properties = {
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "logging.level.org.hibernate.engine.internal.StatisticalLoggingSessionEventListener=OFF"
})
@Transactional
class NPlusOneDemoTest {

    @Autowired
    EntityManager em;

    Statistics stats;

    @BeforeEach
    void setUp() {
        stats = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        Long count = em.createQuery("select count(s) from Showtime s", Long.class).getSingleResult();
        assumeThat(count).as("샘플 데이터가 있어야 실행").isPositive();
        em.clear();
        stats.clear();
    }

    @Test
    @DisplayName("① 그냥 조회: 회차 목록 1번 + 회차마다 공연·공연장을 따로 조회 → N+1")
    void nPlusOne() {
        System.out.println("\n========== ① 그냥 조회 (N+1) ==========");
        List<Showtime> showtimes = em.createQuery("select s from Showtime s", Showtime.class).getResultList();

        for (Showtime s : showtimes) {
            // LAZY라서 여기서 처음 꺼낼 때 SELECT가 나간다
            System.out.printf("  회차 %d | %s | %s%n", s.getId(), s.getPerformance().getTitle(), s.getVenue().getName());
        }
        System.out.printf("👉 회차 %d개를 보여 주는 데 쿼리 %d번%n%n", showtimes.size(), stats.getPrepareStatementCount());
    }

    @Test
    @DisplayName("② fetch join: 회차 + 공연 + 공연장을 JOIN으로 한 번에 → 쿼리 1번")
    void fetchJoin() {
        System.out.println("\n========== ② fetch join ==========");
        List<Showtime> showtimes = em.createQuery(
                "select s from Showtime s join fetch s.performance join fetch s.venue", Showtime.class).getResultList();

        for (Showtime s : showtimes) {
            System.out.printf("  회차 %d | %s | %s%n", s.getId(), s.getPerformance().getTitle(), s.getVenue().getName());
        }
        System.out.printf("👉 회차 %d개를 보여 주는 데 쿼리 %d번%n%n", showtimes.size(), stats.getPrepareStatementCount());
    }
}
