package org.mysite.ticketing.booking.repository;

import java.time.LocalDateTime;
import org.mysite.ticketing.booking.domain.Booking;
import org.mysite.ticketing.booking.domain.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /**
     * B7. 이 회원이 이 회차에 '아직 살아 있는' 결제 대기 예매가 있나?
     * SQL: SELECT EXISTS(SELECT 1 FROM booking
     *      WHERE member_id = ? AND showtime_id = ? AND status = 'PENDING' AND expires_at > ?)
     * 5분이 지난 PENDING은 이미 끝난 것으로 본다 (E2: 조회 시 판단)
     */
    boolean existsByMemberIdAndShowtimeIdAndStatusAndExpiresAtAfter(
            Long memberId, Long showtimeId, BookingStatus status, LocalDateTime now);
}
