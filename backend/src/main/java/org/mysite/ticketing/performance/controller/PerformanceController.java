package org.mysite.ticketing.performance.controller;

import lombok.RequiredArgsConstructor;
import org.mysite.ticketing.global.common.PageResponse;
import org.mysite.ticketing.performance.domain.Genre;
import org.mysite.ticketing.performance.dto.PerformanceDetailResponse;
import org.mysite.ticketing.performance.dto.PerformanceSummaryResponse;
import org.mysite.ticketing.performance.service.PerformanceService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/performances")
@RequiredArgsConstructor
public class PerformanceController {

    private final PerformanceService performanceService;

    /** F1. 공연 목록 (검색·장르·페이지). 예: /api/performances?keyword=하린&page=0&size=12 */
    @GetMapping
    public PageResponse<PerformanceSummaryResponse> getPerformances(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Genre genre,
            @PageableDefault(size = 12, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return performanceService.getPerformances(blankToNull(keyword), genre, pageable);
    }

    /** F2. 공연 상세 (출연자, 평점, 회차별 등급 가격·남은 좌석). 예: /api/performances/2 */
    @GetMapping("/{performanceId}")
    public PerformanceDetailResponse getPerformance(@PathVariable Long performanceId) {
        return performanceService.getPerformanceDetail(performanceId);
    }

    /** "?keyword=" 또는 "?keyword=   "처럼 비어 있으면 검색어 없음으로 본다 */
    private String blankToNull(String keyword) {
        return (keyword == null || keyword.isBlank()) ? null : keyword.trim();
    }
}
