package org.mysite.ticketing.performance.controller;

import lombok.RequiredArgsConstructor;
import org.mysite.ticketing.performance.dto.SeatMapResponse;
import org.mysite.ticketing.performance.service.ShowtimeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/showtimes")
@RequiredArgsConstructor
public class ShowtimeController {

    private final ShowtimeService showtimeService;

    /** F3. 회차 좌석 배치도 + 상태 + 등급별 가격 (🔑 회원). 예: /api/showtimes/1/seats */
    @GetMapping("/{showtimeId}/seats")
    public SeatMapResponse getSeatMap(@PathVariable Long showtimeId) {
        return showtimeService.getSeatMap(showtimeId);
    }
}
