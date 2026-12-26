package org.mysite.ticketing.performance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assumptions.assumeThat;

import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mysite.ticketing.global.error.ErrorCode;
import org.mysite.ticketing.performance.dto.PerformanceDetailResponse;
import org.mysite.ticketing.performance.dto.PerformanceDetailResponse.GradeSeats;
import org.mysite.ticketing.performance.repository.PerformanceRepository;
import org.mysite.ticketing.venue.domain.Grade;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/** 공연 상세 조립 테스트 (local DB 샘플 데이터, 읽기만 함. 좌석은 전부 AVAILABLE 상태) */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Transactional
class PerformanceDetailTest {

    @Autowired PerformanceService performanceService;
    @Autowired PerformanceRepository performanceRepository;
    @Autowired EntityManager em;

    Statistics stats;

    @BeforeEach
    void setUp() {
        assumeThat(performanceRepository.count()).as("샘플 데이터가 있어야 실행").isEqualTo(3);
        em.clear();
        stats = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        stats.clear();
    }

    @Test
    @DisplayName("공연 1 상세: 출연자 2명, 회차 2개, 회차마다 VIP·R·S·A 가격과 남은 좌석 (쿼리 6번)")
    void detail() {
        PerformanceDetailResponse d = performanceService.getPerformanceDetail(1L);
        System.out.println("🎤 " + d.performers());
        d.showtimes().forEach(s -> System.out.println("📅 " + s.showAt() + " " + s.venueName() + " " + s.remainingSeats()));
        System.out.println("👉 쿼리 " + stats.getPrepareStatementCount() + "번");

        assertThat(d.title()).startsWith("LUMEN");
        assertThat(d.performers()).extracting("name").containsExactly("LUMEN", "Paper Moon");
        assertThat(d.averageRating()).isNull();
        assertThat(d.reviewCount()).isZero();
        assertThat(d.showtimes()).hasSize(2);

        // 샘플: 1층 rows 1–4 VIP(240), 5–10 R(360) / 2층 rows 1–4 S(160), 5–10 A(240)
        assertThat(d.showtimes().get(0).remainingSeats()).containsExactly(
                new GradeSeats(Grade.VIP, 165000, 240),
                new GradeSeats(Grade.R, 143000, 360),
                new GradeSeats(Grade.S, 121000, 160),
                new GradeSeats(Grade.A, 99000, 240));
        assertThat(d.showtimes().get(0).showAt()).isBefore(d.showtimes().get(1).showAt());

        assertThat(stats.getPrepareStatementCount()).as("회차가 몇 개든 6번").isEqualTo(6);
    }

    @Test
    @DisplayName("없는 공연 → NOT_FOUND(404)")
    void notFound() {
        assertThatThrownBy(() -> performanceService.getPerformanceDetail(999L))
                .extracting("errorCode").isEqualTo(ErrorCode.NOT_FOUND);
    }
}
