package org.mysite.ticketing.booking.repository;

import java.time.LocalDateTime;
import org.mysite.ticketing.booking.domain.BookingSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingSeatRepository extends JpaRepository<BookingSeat, Long> {

    /**
     * B4. 이 회원이 이 회차에 이미 가진 좌석 수 (CONFIRMED + 아직 살아 있는 PENDING)
     * SQL: SELECT COUNT(*) FROM booking_seat bs JOIN booking b ON bs.booking_id = b.id
     *      WHERE b.member_id = ? AND b.showtime_id = ?
     *        AND (b.status = 'CONFIRMED' OR (b.status = 'PENDING' AND b.expires_at > ?))
     */
    @Query("""
            select count(bs) from BookingSeat bs
            join bs.booking b
            where b.member.id = :memberId
              and b.showtime.id = :showtimeId
              and (b.status = org.mysite.ticketing.booking.domain.BookingStatus.CONFIRMED
                   or (b.status = org.mysite.ticketing.booking.domain.BookingStatus.PENDING and b.expiresAt > :now))
            """)
    long countActiveSeats(@Param("memberId") Long memberId, @Param("showtimeId") Long showtimeId,
                          @Param("now") LocalDateTime now);
}
