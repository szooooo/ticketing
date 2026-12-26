package org.mysite.ticketing.review.repository;

import java.util.List;
import org.mysite.ticketing.review.domain.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    /** F1·F2. 여러 공연의 평균 평점과 리뷰 수를 한 번에 (IN + GROUP BY). 리뷰가 없는 공연은 결과에 없다 */
    @Query("""
            select new org.mysite.ticketing.review.repository.RatingSummary(r.performance.id, avg(r.rating), count(r))
            from Review r
            where r.performance.id in :performanceIds
            group by r.performance.id
            """)
    List<RatingSummary> findRatingSummaries(@Param("performanceIds") List<Long> performanceIds);
}
