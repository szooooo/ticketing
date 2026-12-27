package org.mysite.ticketing.venue.repository;

import java.util.List;
import org.mysite.ticketing.venue.domain.Seat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    /** 좌석 + 구역 (응답의 "1층 A구역 1열 1번" 라벨용). 잠그지 않는 일반 조회 */
    @Query("select se from Seat se join fetch se.section where se.id in :ids order by se.id")
    List<Seat> findWithSectionByIdIn(@Param("ids") List<Long> ids);
}
