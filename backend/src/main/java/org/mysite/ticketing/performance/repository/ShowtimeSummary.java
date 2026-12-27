package org.mysite.ticketing.performance.repository;

import java.time.LocalDateTime;

public record ShowtimeSummary (
        Long performanceId,
        LocalDateTime firstShowAt,
        LocalDateTime lastShowAt,
        String venueName
){
}
