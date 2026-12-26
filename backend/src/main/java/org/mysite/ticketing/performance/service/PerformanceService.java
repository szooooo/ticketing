package org.mysite.ticketing.performance.service;

import lombok.RequiredArgsConstructor;
import org.mysite.ticketing.global.common.PageResponse;
import org.mysite.ticketing.performance.domain.Genre;
import org.mysite.ticketing.performance.domain.Performance;
import org.mysite.ticketing.performance.dto.PerformanceSummaryResponse;
import org.mysite.ticketing.performance.repository.*;
import org.mysite.ticketing.review.repository.RatingSummary;
import org.mysite.ticketing.review.repository.ReviewRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PerformanceService {
    private final PerformanceRepository performanceRepository;
    private final PerformerRepository performerRepository;
    private final ShowtimeRepository showtimeRepository;
    private final ReviewRepository reviewRepository;

    public PageResponse<PerformanceSummaryResponse> getPerformances(String keyword, Genre genre, Pageable pageable) {
        Page<Performance> page = performanceRepository.search(keyword, genre, pageable);

        if (page.isEmpty()) {
            return PageResponse.from(page.map(p -> (PerformanceSummaryResponse) null));
        }

        List<Long> ids = page.getContent().stream().map(Performance::getId).toList();

        Map<Long, String> headliners = performerRepository.findHeadliners(ids).stream()
                .collect(Collectors.toMap(HeadlinerRow::performanceId, HeadlinerRow::name, (first, second) -> first));

        Map<Long, ShowtimeSummary> showtimes = showtimeRepository.findSummaries(ids).stream()
                .collect(Collectors.toMap(ShowtimeSummary::performanceId, Function.identity()));

        Map<Long, RatingSummary> ratings = reviewRepository.findRatingSummaries(ids).stream()
                .collect(Collectors.toMap(RatingSummary::performanceId, Function.identity()));

        Page<PerformanceSummaryResponse> cards = page.map(p -> PerformanceSummaryResponse.of(
                p,
                headliners.get(p.getId()),
                showtimes.get(p.getId()),
                ratings.get(p.getId())));

        return PageResponse.from(cards);
    }
}
