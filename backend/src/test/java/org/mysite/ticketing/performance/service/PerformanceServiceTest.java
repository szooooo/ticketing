package org.mysite.ticketing.performance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assumptions.assumeThat;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mysite.ticketing.global.common.PageResponse;
import org.mysite.ticketing.performance.dto.PerformanceSummaryResponse;
import org.mysite.ticketing.performance.repository.PerformanceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

/** 공연 목록 조립 테스트 (local DB 샘플 데이터, 읽기만 함) */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Transactional
class PerformanceServiceTest {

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
    @DisplayName("전체 목록: 카드 3개가 헤드라이너·공연장·날짜까지 채워진다")
    void cards() {
        PageResponse<PerformanceSummaryResponse> result =
                performanceService.getPerformances(null, null, PageRequest.of(0, 12, Sort.by("id")));
        result.content().forEach(c -> System.out.println("🎫 " + c));

        assertThat(result.totalElements()).isEqualTo(3);
        PerformanceSummaryResponse lumen = result.content().get(0);
        assertThat(lumen.headliner()).isEqualTo("LUMEN");
        assertThat(lumen.venueName()).isEqualTo("블루문 아레나");
        assertThat(lumen.startDate()).isEqualTo(LocalDate.of(2027, 1, 16));
        assertThat(lumen.endDate()).isEqualTo(LocalDate.of(2027, 1, 17));
        assertThat(lumen.averageRating()).as("리뷰가 없으면 null").isNull();
        assertThat(result.content()).extracting(PerformanceSummaryResponse::headliner)
                .containsExactly("LUMEN", "하린", "CORAL");
    }

    @Test
    @DisplayName("쿼리 횟수: 공연이 몇 개든 4번 (공연 1 + 헤드라이너 1 + 회차 1 + 평점 1)")
    void queryCount() {
        performanceService.getPerformances(null, null, PageRequest.of(0, 12, Sort.by("id")));

        System.out.println("👉 쿼리 " + stats.getPrepareStatementCount() + "번");
        assertThat(stats.getPrepareStatementCount()).isEqualTo(4);
    }

    @Test
    @DisplayName("검색 결과가 없으면 1번만 (②③④ 생략) + 빈 목록")
    void emptyResult() {
        PageResponse<PerformanceSummaryResponse> result =
                performanceService.getPerformances("없는공연", null, PageRequest.of(0, 12));

        assertThat(result.content()).isEmpty();
        assertThat(result.totalElements()).isZero();
        assertThat(stats.getPrepareStatementCount()).isEqualTo(1);
    }
}
