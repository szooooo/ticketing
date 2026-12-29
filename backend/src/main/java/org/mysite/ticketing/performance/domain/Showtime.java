package org.mysite.ticketing.performance.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.mysite.ticketing.global.error.BusinessException;
import org.mysite.ticketing.global.error.ErrorCode;
import org.mysite.ticketing.venue.domain.Venue;
import java.time.LocalDateTime;

/** 회차 (docs/03_ERD.md - showtime) */
@Entity
@Getter
@Table(name = "showtime")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Showtime {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performance_id", nullable = false)
    private Performance performance;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    @Column(nullable = false)
    private LocalDateTime showAt;

    @Column(nullable = false)
    private LocalDateTime bookingOpenAt;

    /** 예매 마감: 공연 시작 몇 시간 전 */
    private static final int BOOKING_CLOSE_HOURS = 1;

    /** B1, B2. 지금 이 회차를 예매할 수 있나? 안 되면 예외 */
    public void validateBookable(LocalDateTime now) {
        if (now.isBefore(this.bookingOpenAt)) {
            throw new BusinessException(ErrorCode.BOOKING_NOT_OPEN);
        }
        if (!now.isBefore(this.showAt.minusHours(BOOKING_CLOSE_HOURS))) {
            throw new BusinessException(ErrorCode.BOOKING_CLOSED);
        }
    }

    public static Showtime create(Performance performance, Venue venue,
                                  LocalDateTime showAt, LocalDateTime bookingOpenAt) {
        Showtime showtime = new Showtime();

        showtime.performance = performance;
        showtime.venue = venue;
        showtime.showAt = showAt;
        showtime.bookingOpenAt = bookingOpenAt;

        return showtime;


    }


}
