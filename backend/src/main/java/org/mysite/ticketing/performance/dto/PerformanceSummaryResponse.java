package org.mysite.ticketing.performance.dto;

import java.time.LocalDate;
import org.mysite.ticketing.performance.domain.Performance;
import org.mysite.ticketing.performance.repository.ShowtimeSummary;
import org.mysite.ticketing.review.repository.RatingSummary;

/** F1. 공연 목록의 카드 하나 */
public record PerformanceSummaryResponse(
        Long id,
        String title,
        String headliner,        // 헤드라이너가 없으면 null
        String posterUrl,
        String venueName,        // 회차가 없으면 null
        LocalDate startDate,     // 첫 회차 날짜, 회차가 없으면 null
        LocalDate endDate,       // 마지막 회차 날짜
        Double averageRating     // 소수 첫째 자리, 리뷰가 없으면 null
) {

    /** 4개 쿼리 결과를 카드 하나로 합친다. 없는 값(null)은 그대로 null로 둔다 */
    public static PerformanceSummaryResponse of(Performance performance, String headliner,
                                                ShowtimeSummary showtime, RatingSummary rating) {
        return new PerformanceSummaryResponse(
                performance.getId(),
                performance.getTitle(),
                headliner,
                performance.getPosterUrl(),
                showtime == null ? null : showtime.venueName(),
                showtime == null ? null : showtime.firstShowAt().toLocalDate(),
                showtime == null ? null : showtime.lastShowAt().toLocalDate(),
                rating == null ? null : Math.round(rating.averageRating() * 10) / 10.0);
    }
}
