package org.mysite.ticketing.performance.repository;

import java.util.List;
import org.mysite.ticketing.performance.domain.ShowtimePrice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShowtimePriceRepository extends JpaRepository<ShowtimePrice, Long> {

    /** F2. 여러 회차의 등급별 가격을 한 번에. 메서드 이름 = 쿼리: WHERE showtime_id IN (?) */
    List<ShowtimePrice> findByShowtimeIdIn(List<Long> showtimeIds);
}
