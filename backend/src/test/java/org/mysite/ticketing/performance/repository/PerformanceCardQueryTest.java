package org.mysite.ticketing.performance.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assumptions.assumeThat;

import java.time.LocalDateTime;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mysite.ticketing.review.repository.RatingSummary;
import org.mysite.ticketing.review.repository.ReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;

/**
 * 공연 카드용 IN + GROUP BY 쿼리 테스트 (local DB 샘플 데이터, 읽기만 함)
 * 샘플 회차: 공연1 = 2027-01-16 19:00, 01-17 17:00 / 공연2 = 02-13 19:00, 02-14 17:00 / 공연3 = 03-20 18:00
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Transactional
class PerformanceCardQueryTest {

    @Autowired ShowtimeRepository showtimeRepository;
    @Autowired PerformerRepository performerRepository;
    @Autowired ReviewRepository reviewRepository;
    @Autowired EntityManager em;

    private final List<Long> ids = List.of(1L, 2L, 3L);

    @BeforeEach
    void requireSampleData() {
        assumeThat(showtimeRepository.count()).as("샘플 데이터가 있어야 실행").isEqualTo(5);
    }

    @Test
    @DisplayName("③ 회차 요약: 공연별 첫·마지막 공연 일시와 공연장 (쿼리 1번)")
    void showtimeSummaries() {
        Statistics stats = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        stats.clear();

        List<ShowtimeSummary> result = showtimeRepository.findSummaries(ids);
        result.forEach(r -> System.out.println("📅 " + r));

        assertThat(stats.getPrepareStatementCount()).as("공연 3개인데 쿼리는 1번").isEqualTo(1);
        assertThat(result).hasSize(3);
        ShowtimeSummary first = result.stream().filter(r -> r.performanceId() == 1L).findFirst().orElseThrow();
        assertThat(first.firstShowAt()).isBefore(first.lastShowAt());
        assertThat(first.venueName()).isEqualTo("블루문 아레나");
        ShowtimeSummary third = result.stream().filter(r -> r.performanceId() == 3L).findFirst().orElseThrow();
        assertThat(third.firstShowAt()).as("회차가 1개면 첫 = 마지막").isEqualTo(third.lastShowAt());
    }

    @Test
    @DisplayName("② 헤드라이너: 공연별 대표 출연자만 (GUEST 제외)")
    void headliners() {
        List<HeadlinerRow> result = performerRepository.findHeadliners(ids);
        result.forEach(r -> System.out.println("🎤 " + r));

        assertThat(result).extracting(HeadlinerRow::name).containsExactly("LUMEN", "하린", "CORAL");
    }

    @Test
    @DisplayName("④ 평점: 아직 리뷰가 없으면 결과가 비어 있다 (조립할 때 0으로 처리해야 함)")
    void ratings() {
        List<RatingSummary> result = reviewRepository.findRatingSummaries(ids);
        System.out.println("⭐ " + result);

        assertThat(result).isEmpty();
    }
}
