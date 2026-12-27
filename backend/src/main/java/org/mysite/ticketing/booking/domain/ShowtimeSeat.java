package org.mysite.ticketing.booking.domain;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.mysite.ticketing.global.error.BusinessException;
import org.mysite.ticketing.global.error.ErrorCode;
import org.mysite.ticketing.performance.domain.Showtime;
import org.mysite.ticketing.venue.domain.Seat;

import java.time.LocalDateTime;

/** 회차별 좌석 상태 (docs/03_ERD.md - showtime_seat). 상태는 hold / sell / release로만 바뀐다. */
@Entity
@Getter
@Table(name = "showtime_seat", uniqueConstraints = @UniqueConstraint(columnNames={"showtime_id","seat_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShowtimeSeat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "showtime_id", nullable = false)
    private Showtime showtime;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seat_id", nullable = false)
    private Seat seat;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false,length = 10)
    private ShowtimeSeatStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="booking_id")
    private Booking booking;

    @Column
    private LocalDateTime heldUntil;

    @Version
    private Long version;

    public static ShowtimeSeat create(Showtime showtime, Seat seat) {
        ShowtimeSeat showtimeSeat = new ShowtimeSeat();

        showtimeSeat.showtime = showtime;
        showtimeSeat.seat = seat;
        showtimeSeat.status = ShowtimeSeatStatus.AVAILABLE;

        return showtimeSeat;
    }

    public void hold(Booking booking) {
        if(this.status != ShowtimeSeatStatus.AVAILABLE) {
            throw new BusinessException(ErrorCode.SEAT_ALREADY_TAKEN);
        }

        this.status = ShowtimeSeatStatus.HELD;
        this.booking = booking;
        this.heldUntil = booking.getExpiresAt();
    }

    public void sell() {
        if(this.status != ShowtimeSeatStatus.HELD) {
            throw new BusinessException(ErrorCode.INVALID_BOOKING_STATUS);
        }

        this.status = ShowtimeSeatStatus.SOLD;
        this.heldUntil = null;
    }

    public void release() {
        if(this.status == ShowtimeSeatStatus.AVAILABLE) {
            throw new BusinessException(ErrorCode.INVALID_BOOKING_STATUS);
        }

        this.status = ShowtimeSeatStatus.AVAILABLE;
        this.booking = null;
        this.heldUntil = null;
    }

    public boolean isAvailableAt(LocalDateTime now) {
        if(this.status == ShowtimeSeatStatus.AVAILABLE) {
            return true;
        }
        return this.status == ShowtimeSeatStatus.HELD
                && !now.isBefore(this.heldUntil);
    }
}
