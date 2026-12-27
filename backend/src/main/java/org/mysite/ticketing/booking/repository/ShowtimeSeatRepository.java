package org.mysite.ticketing.booking.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.mysite.ticketing.booking.domain.ShowtimeSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShowtimeSeatRepository extends JpaRepository<ShowtimeSeat, Long> {

    /**
     * F2. 여러 회차의 등급별 남은 좌석 수 (IN + GROUP BY 두 기준)
     * "남은 좌석" = AVAILABLE + 선점 시간(heldUntil)이 지난 HELD (규칙 E2: 조회 시 판단)
     * SQL: SELECT ss.showtime_id, se.grade, COUNT(*)
     *      FROM showtime_seat ss JOIN seat se ON ss.seat_id = se.id
     *      WHERE ss.showtime_id IN (?)
     *        AND (ss.status = 'AVAILABLE' OR (ss.status = 'HELD' AND ss.held_until <= ?))
     *      GROUP BY ss.showtime_id, se.grade
     */
    @Query("""
            select new org.mysite.ticketing.booking.repository.RemainingSeatRow(ss.showtime.id, se.grade, count(ss))
            from ShowtimeSeat ss
            join ss.seat se
            where ss.showtime.id in :showtimeIds
              and (ss.status = org.mysite.ticketing.booking.domain.ShowtimeSeatStatus.AVAILABLE
                   or (ss.status = org.mysite.ticketing.booking.domain.ShowtimeSeatStatus.HELD and ss.heldUntil <= :now))
            group by ss.showtime.id, se.grade
            """)
    List<RemainingSeatRow> countRemaining(@Param("showtimeIds") List<Long> showtimeIds, @Param("now") LocalDateTime now);

    /**
     * F3. 한 회차의 좌석 1,000개를 좌석·구역 정보까지 한 번에 (fetch join 2단계 → 쿼리 1번)
     * SQL: SELECT ss.*, se.*, sec.* FROM showtime_seat ss
     *      JOIN seat se ON ss.seat_id = se.id JOIN section sec ON se.section_id = sec.id
     *      WHERE ss.showtime_id = ? ORDER BY sec.id, se.row_no, se.seat_no
     */
    @Query("""
            select ss from ShowtimeSeat ss
            join fetch ss.seat se
            join fetch se.section sec
            where ss.showtime.id = :showtimeId
            order by sec.id, se.rowNo, se.seatNo
            """)
    List<ShowtimeSeat> findSeatMap(@Param("showtimeId") Long showtimeId);
}
