package org.mysite.ticketing.booking.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.mysite.ticketing.venue.domain.Seat;

/** 예매에 포함된 좌석 (docs/03_ERD.md - booking_seat). price는 예매 당시 가격 스냅샷 */
@Entity
@Getter
@Table(name = "booking_seat")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookingSeat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seat_id", nullable = false)
    private Seat seat;

    @Column(nullable = false)
    private int price;

    public static BookingSeat create(Booking booking, Seat seat, int price) {
        BookingSeat bookingSeat = new BookingSeat();
        bookingSeat.booking = booking;
        bookingSeat.seat = seat;
        bookingSeat.price = price;
        return bookingSeat;
    }

}
