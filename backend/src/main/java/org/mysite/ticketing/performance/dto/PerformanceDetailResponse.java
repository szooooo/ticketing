package org.mysite.ticketing.performance.dto;

import java.time.LocalDateTime;
import java.util.List;
import org.mysite.ticketing.performance.domain.Performance;
import org.mysite.ticketing.performance.domain.Performer;
import org.mysite.ticketing.performance.domain.PerformerRole;
import org.mysite.ticketing.performance.domain.Showtime;
import org.mysite.ticketing.review.repository.RatingSummary;
import org.mysite.ticketing.venue.domain.Grade;

/** F2. 공연 상세 */
public record PerformanceDetailResponse(
        Long id,
        String title,
        String description,
        Integer runningTime,
        String ageRating,
        String posterUrl,
        List<PerformerInfo> performers,
        Double averageRating,      // 리뷰가 없으면 null
        long reviewCount,
        List<ShowtimeInfo> showtimes
) {

    public record PerformerInfo(String name, PerformerRole role) {
        public static PerformerInfo from(Performer performer) {
            return new PerformerInfo(performer.getName(), performer.getRole());
        }
    }

    public record ShowtimeInfo(Long id, LocalDateTime showAt, LocalDateTime bookingOpenAt, String venueName,
                               List<GradeSeats> remainingSeats) {
        public static ShowtimeInfo of(Showtime showtime, List<GradeSeats> remainingSeats) {
            return new ShowtimeInfo(showtime.getId(), showtime.getShowAt(), showtime.getBookingOpenAt(),
                    showtime.getVenue().getName(), remainingSeats);
        }
    }

    /** 등급 하나: 가격 + 남은 좌석 수 */
    public record GradeSeats(Grade grade, int price, long remaining) {
    }

    public static PerformanceDetailResponse of(Performance performance, List<PerformerInfo> performers,
                                               RatingSummary rating, List<ShowtimeInfo> showtimes) {
        return new PerformanceDetailResponse(
                performance.getId(), performance.getTitle(), performance.getDescription(),
                performance.getRunningTime(), performance.getAgeRating(), performance.getPosterUrl(),
                performers,
                rating == null ? null : Math.round(rating.averageRating() * 10) / 10.0,
                rating == null ? 0 : rating.reviewCount(),
                showtimes);
    }
}
