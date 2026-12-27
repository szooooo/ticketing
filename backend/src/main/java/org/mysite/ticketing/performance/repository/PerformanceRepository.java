package org.mysite.ticketing.performance.repository;

import org.mysite.ticketing.performance.domain.Genre;
import org.mysite.ticketing.performance.domain.Performance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PerformanceRepository extends JpaRepository<Performance, Long> {
    @Query("""
            select p from Performance p
            where (:keyword is null
                   or p.title like concat('%', :keyword, '%')
                   or exists (select 1 from Performer pf
                              where pf.performance = p
                                and pf.name like concat('%', :keyword, '%')))
              and (:genre is null or p.genre = :genre )
            """)
    Page<Performance> search(@Param("keyword") String keyword,
                             @Param("genre") Genre genre,
                             Pageable pageable);

}
