package org.mysite.ticketing.performance.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.mysite.ticketing.booking.domain.ShowtimeSeat;
import org.mysite.ticketing.booking.repository.ShowtimeSeatRepository;
import org.mysite.ticketing.global.error.BusinessException;
import org.mysite.ticketing.global.error.ErrorCode;
import org.mysite.ticketing.performance.domain.ShowtimePrice;
import org.mysite.ticketing.performance.dto.SeatMapResponse;
import org.mysite.ticketing.performance.dto.SeatMapResponse.PriceInfo;
import org.mysite.ticketing.performance.dto.SeatMapResponse.SeatInfo;
import org.mysite.ticketing.performance.dto.SeatMapResponse.SeatStatus;
import org.mysite.ticketing.performance.dto.SeatMapResponse.SectionInfo;
import org.mysite.ticketing.performance.repository.ShowtimePriceRepository;
import org.mysite.ticketing.performance.repository.ShowtimeRepository;
import org.mysite.ticketing.venue.domain.Seat;
import org.mysite.ticketing.venue.domain.Section;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShowtimeService {

    private final ShowtimeRepository showtimeRepository;
    private final ShowtimePriceRepository showtimePriceRepository;
    private final ShowtimeSeatRepository showtimeSeatRepository;

    /** F3. 회차 좌석 배치도: 쿼리 3번 (회차 확인 + 가격 + 좌석 1,000개 fetch join) */
    public SeatMapResponse getSeatMap(Long showtimeId) {
        if (!showtimeRepository.existsById(showtimeId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }

        List<PriceInfo> prices = showtimePriceRepository.findByShowtimeIdIn(List.of(showtimeId)).stream()
                .sorted(Comparator.comparing(ShowtimePrice::getGrade))
                .map(p -> new PriceInfo(p.getGrade(), p.getPrice()))
                .toList();

        LocalDateTime now = LocalDateTime.now();

        // 구역별로 묶기 (쿼리에서 구역 → 열 → 번호 순으로 정렬해 왔으므로 순서 유지: LinkedHashMap)
        Map<Section, List<SeatInfo>> bySection = new LinkedHashMap<>();
        for (ShowtimeSeat showtimeSeat : showtimeSeatRepository.findSeatMap(showtimeId)) {
            Seat seat = showtimeSeat.getSeat();
            SeatStatus status = showtimeSeat.isAvailableAt(now) ? SeatStatus.AVAILABLE : SeatStatus.SOLD;   // 규칙 E2
            bySection.computeIfAbsent(seat.getSection(), s -> new ArrayList<>())
                    .add(new SeatInfo(seat.getId(), seat.getRowNo(), seat.getSeatNo(), seat.getGrade(),
                            seat.getPosX(), seat.getPosY(), status));
        }

        List<SectionInfo> sections = bySection.entrySet().stream()
                .map(e -> new SectionInfo(e.getKey().getId(), e.getKey().getFloor(), e.getKey().getName(),
                        e.getKey().getType(), e.getValue()))
                .toList();

        return new SeatMapResponse(showtimeId, prices, sections);
    }
}
