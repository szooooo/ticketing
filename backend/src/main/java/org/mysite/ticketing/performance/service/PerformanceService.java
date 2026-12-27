package org.mysite.ticketing.performance.service;

import lombok.RequiredArgsConstructor;
import org.mysite.ticketing.booking.repository.RemainingSeatRow;
import org.mysite.ticketing.booking.repository.ShowtimeSeatRepository;
import org.mysite.ticketing.global.common.PageResponse;
import org.mysite.ticketing.global.error.BusinessException;
import org.mysite.ticketing.global.error.ErrorCode;
import org.mysite.ticketing.performance.domain.Genre;
import org.mysite.ticketing.performance.domain.Performance;
import org.mysite.ticketing.performance.domain.Showtime;
import org.mysite.ticketing.performance.domain.ShowtimePrice;
import org.mysite.ticketing.performance.dto.PerformanceDetailResponse;
import org.mysite.ticketing.performance.dto.PerformanceDetailResponse.GradeSeats;
import org.mysite.ticketing.performance.dto.PerformanceDetailResponse.ShowtimeInfo;
import org.mysite.ticketing.performance.dto.PerformanceSummaryResponse;
import org.mysite.ticketing.performance.repository.*;
import org.mysite.ticketing.review.repository.RatingSummary;
import org.mysite.ticketing.review.repository.ReviewRepository;
import org.mysite.ticketing.venue.domain.Grade;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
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
    private final ShowtimePriceRepository showtimePriceRepository;
    private final ShowtimeSeatRepository showtimeSeatRepository;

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

    public PerformanceDetailResponse getPerformanceDetail(Long performanceId) {
        Performance performance = performanceRepository.findById(performanceId).orElseThrow(
                ()->new BusinessException(ErrorCode.NOT_FOUND)
        );

        List<PerformanceDetailResponse.PerformerInfo> performers =
                performerRepository.findByPerformanceIdOrderByIdAsc(performanceId).stream()
                        .map(PerformanceDetailResponse.PerformerInfo::from)
                        .toList();


        RatingSummary rating = reviewRepository.findRatingSummaries(List.of(performanceId)).stream()
                .findFirst()
                .orElse(null);

        List<Showtime> showtimes = showtimeRepository.findWithVenueByPerformanceId(performanceId);

        if(showtimes.isEmpty()){
            return PerformanceDetailResponse.of(performance, performers, rating, List.of());
        }
        List<Long> showtimeIds = showtimes.stream().map(Showtime::getId).toList();

        Map<Long, List<ShowtimePrice>> prices = showtimePriceRepository.findByShowtimeIdIn(showtimeIds).stream()
                .collect(Collectors.groupingBy(p -> p.getShowtime().getId()));
        Map<Long, Map<Grade, Long>> remaining = showtimeSeatRepository.countRemaining(showtimeIds, LocalDateTime.now()).stream()
                .collect(Collectors.groupingBy(RemainingSeatRow::showtimeId,
                        Collectors.toMap(RemainingSeatRow::grade, RemainingSeatRow::remaining)));

        List<ShowtimeInfo> showtimeInfos = showtimes.stream()
                .map(s -> {
                    Map<Grade, Long> seatsOfShowtime = remaining.getOrDefault(s.getId(), Map.of());
                    List<GradeSeats> grades = prices.getOrDefault(s.getId(), List.of()).stream()
                            .sorted(Comparator.comparing(ShowtimePrice::getGrade))       // VIP, R, S, A 순서
                            .map(p -> new GradeSeats(p.getGrade(), p.getPrice(),
                                    seatsOfShowtime.getOrDefault(p.getGrade(), 0L)))
                            .toList();
                    return ShowtimeInfo.of(s, grades);
                })
                .toList();

        return PerformanceDetailResponse.of(performance, performers, rating, showtimeInfos);
    }
}
