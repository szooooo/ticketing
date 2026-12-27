package org.mysite.ticketing.performance.dto;

import java.util.List;
import org.mysite.ticketing.venue.domain.Grade;
import org.mysite.ticketing.venue.domain.SectionType;

/** F3. 회차 좌석 배치도 */
public record SeatMapResponse(Long showtimeId, List<PriceInfo> prices, List<SectionInfo> sections) {

    public record PriceInfo(Grade grade, int price) {
    }

    public record SectionInfo(Long id, String floor, String name, SectionType type, List<SeatInfo> seats) {
    }

    /** status는 화면용 두 가지만: AVAILABLE(선택 가능) / SOLD(선택 불가 — 결제 중인 HELD 포함) */
    public record SeatInfo(Long id, int rowNo, int seatNo, Grade grade, int posX, int posY, SeatStatus status) {
    }

    public enum SeatStatus { AVAILABLE, SOLD }
}
