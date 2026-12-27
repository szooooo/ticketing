package org.mysite.ticketing.performance.repository;

import java.util.List;
import org.mysite.ticketing.performance.domain.Performer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PerformerRepository extends JpaRepository<Performer, Long> {

    /** F1. 여러 공연의 헤드라이너를 한 번에 (IN) */
    @Query("""
            select new org.mysite.ticketing.performance.repository.HeadlinerRow(pf.performance.id, pf.name)
            from Performer pf
            where pf.performance.id in :performanceIds
              and pf.role = org.mysite.ticketing.performance.domain.PerformerRole.HEADLINER
            order by pf.id
            """)
    List<HeadlinerRow> findHeadliners(@Param("performanceIds") List<Long> performanceIds);

    /** F2. 한 공연의 출연자 전체 (등록 순서대로). 메서드 이름 = 쿼리: WHERE performance_id = ? ORDER BY id */
    List<Performer> findByPerformanceIdOrderByIdAsc(Long performanceId);
}
