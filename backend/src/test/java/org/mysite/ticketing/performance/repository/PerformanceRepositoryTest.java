package org.mysite.ticketing.performance.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assumptions.assumeThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mysite.ticketing.performance.domain.Genre;
import org.mysite.ticketing.performance.domain.Performance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

/**
 * 공연 검색 쿼리 테스트 (local DB의 샘플 데이터 사용, 읽기만 함)
 * 샘플: 1 LUMEN 2027 LIVE TOUR [Afterglow] (LUMEN, Paper Moon) / 2 Blue Night Tour 2027 (하린) / 3 CORAL WAVE CONCERT (CORAL, Echo Garden, 윤슬)
 */
@SpringBootTest
@Transactional
class PerformanceRepositoryTest {

    @Autowired
    PerformanceRepository performanceRepository;

    private final PageRequest firstPage = PageRequest.of(0, 12, Sort.by("id"));

    @BeforeEach
    void requireSampleData() {
        assumeThat(performanceRepository.count()).as("샘플 데이터가 있어야 실행").isEqualTo(3);
    }

    private Page<Performance> search(String keyword, Genre genre) {
        Page<Performance> page = performanceRepository.search(keyword, genre, firstPage);
        System.out.printf("🔎 keyword=%s, genre=%s → %s%n", keyword, genre,
                page.getContent().stream().map(Performance::getTitle).toList());
        return page;
    }

    @Test
    @DisplayName("검색어·장르 없음 → 전체 3개")
    void all() {
        assertThat(search(null, null).getTotalElements()).isEqualTo(3);
    }

    @Test
    @DisplayName("제목으로 검색: 'Tour' → LUMEN, Blue Night")
    void byTitle() {
        assertThat(search("Tour", null).getContent())
                .extracting(Performance::getTitle)
                .containsExactly("LUMEN 2027 LIVE TOUR [Afterglow]", "Blue Night Tour 2027");
    }

    @Test
    @DisplayName("출연자 이름으로 검색: '하린'(제목에는 없음) → Blue Night")
    void byPerformer() {
        assertThat(search("하린", null).getContent())
                .extracting(Performance::getTitle)
                .containsExactly("Blue Night Tour 2027");
    }

    @Test
    @DisplayName("출연자 여러 명이 맞아도 공연은 한 번만: 'o'(Echo Garden, CORAL…) → 중복 없음")
    void noDuplicates() {
        Page<Performance> page = search("o", null);
        assertThat(page.getContent()).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("없는 검색어 → 0개")
    void noResult() {
        assertThat(search("없는공연", null).getTotalElements()).isZero();
    }

    @Test
    @DisplayName("장르 CONCERT → 3개")
    void byGenre() {
        assertThat(search(null, Genre.CONCERT).getTotalElements()).isEqualTo(3);
    }

    @Test
    @DisplayName("페이징: 2개씩 → 1페이지에 2개, 전체 3개, 총 2페이지")
    void paging() {
        Page<Performance> page = performanceRepository.search(null, null, PageRequest.of(0, 2, Sort.by("id")));

        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getTotalPages()).isEqualTo(2);

        Page<Performance> second = performanceRepository.search(null, null, PageRequest.of(1, 2, Sort.by("id")));
        assertThat(second.getContent()).extracting(Performance::getTitle).containsExactly("CORAL WAVE CONCERT");
    }
}
