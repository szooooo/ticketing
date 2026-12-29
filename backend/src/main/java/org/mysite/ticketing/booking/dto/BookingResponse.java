package org.mysite.ticketing.booking.dto;

import java.time.LocalDateTime;
import java.util.List;
import org.mysite.ticketing.booking.domain.Booking;
import org.mysite.ticketing.booking.domain.BookingStatus;
import org.mysite.ticketing.venue.domain.Grade;
import org.mysite.ticketing.venue.domain.Seat;

/** K1 응답 */
public record BookingResponse(Long bookingId, BookingStatus status, int totalPrice,
                              LocalDateTime expiresAt, List<SeatLine> seats) {

    public static BookingResponse of(Booking booking, List<SeatLine> seats) {
        return new BookingResponse(booking.getId(), booking.getStatus(), booking.getTotalPrice(),
                booking.getExpiresAt(), seats);
    }

    /** 예: { seatId: 101, label: "1층 A구역 1열 1번", grade: VIP, price: 165000 } */
    public record SeatLine(Long seatId, String label, Grade grade, int price) {

        public static SeatLine of(Seat seat, int price) {
            String label = seat.getSection().getFloor() + " " + seat.getSection().getName() + "구역 "
                    + seat.getRowNo() + "열 " + seat.getSeatNo() + "번";
            return new SeatLine(seat.getId(), label, seat.getGrade(), price);
        }
    }
}
