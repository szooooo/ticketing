package org.mysite.ticketing.performance.repository;

import java.util.List;
import org.mysite.ticketing.performance.domain.Showtime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {

    /**
     * F1. 여러 공연의 회차 요약을 한 번에 (IN + GROUP BY)
     * SQL: SELECT s.performance_id, MIN(s.show_at), MAX(s.show_at), MIN(v.name)
     *      FROM showtime s JOIN venue v ON s.venue_id = v.id
     *      WHERE s.performance_id IN (?) GROUP BY s.performance_id
     */
    @Query("""
            select new org.mysite.ticketing.performance.repository.ShowtimeSummary(
                       s.performance.id, min(s.showAt), max(s.showAt), min(v.name))
            from Showtime s
            join s.venue v
            where s.performance.id in :performanceIds
            group by s.performance.id
            """)
    List<ShowtimeSummary> findSummaries(@Param("performanceIds") List<Long> performanceIds);
}
