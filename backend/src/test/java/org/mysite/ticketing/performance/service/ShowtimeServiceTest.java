package org.mysite.ticketing.performance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assumptions.assumeThat;

import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mysite.ticketing.performance.dto.SeatMapResponse;
import org.mysite.ticketing.performance.repository.ShowtimeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/** 회차 좌석 배치도 테스트 (local DB 샘플 데이터, 읽기만 함) */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Transactional
class ShowtimeServiceTest {

    @Autowired ShowtimeService showtimeService;
    @Autowired ShowtimeRepository showtimeRepository;
    @Autowired EntityManager em;

    @Test
    @DisplayName("좌석 1,000개 + 구역 5개 + 가격 4개를 쿼리 3번으로 (N+1이면 1,000번 넘게)")
    void seatMapQueryCount() {
        assumeThat(showtimeRepository.count()).as("샘플 데이터가 있어야 실행").isEqualTo(5);
        em.clear();
        Statistics stats = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        stats.clear();

        SeatMapResponse map = showtimeService.getSeatMap(1L);

        System.out.println("👉 좌석 " + map.sections().stream().mapToInt(s -> s.seats().size()).sum()
                + "개, 쿼리 " + stats.getPrepareStatementCount() + "번");
        assertThat(map.sections()).hasSize(5);
        assertThat(map.sections()).allSatisfy(s -> assertThat(s.seats()).hasSize(200));
        assertThat(map.prices()).hasSize(4);
        assertThat(stats.getPrepareStatementCount()).isEqualTo(3);
    }
}
