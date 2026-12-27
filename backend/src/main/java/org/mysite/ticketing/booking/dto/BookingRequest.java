package org.mysite.ticketing.booking.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** K1 요청. 금액은 받지 않는다 (B8: 서버가 계산). 좌석 수 1~4는 업무 규칙(B3)이라 Service에서 확인 */
public record BookingRequest(
        @NotNull Long showtimeId,
        @NotNull List<@NotNull Long> seatIds
) {
}
