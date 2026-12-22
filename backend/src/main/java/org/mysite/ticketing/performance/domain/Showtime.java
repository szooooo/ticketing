package org.mysite.ticketing.performance.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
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
