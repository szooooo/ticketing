package org.mysite.ticketing.performance.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.mysite.ticketing.global.error.ErrorCode;

/** B1, B2: 오픈 3/1 20:00, 공연 3/10 19:00 → 예매 마감 3/10 18:00 */
class ShowtimeTest {

    private static final LocalDateTime OPEN = LocalDateTime.of(2027, 3, 1, 20, 0);
    private static final LocalDateTime SHOW = LocalDateTime.of(2027, 3, 10, 19, 0);
    private final Showtime showtime = Showtime.create(null, null, SHOW, OPEN);

    @Test
    void 오픈_1초_전에는_BOOKING_NOT_OPEN() {
        assertThatThrownBy(() -> showtime.validateBookable(OPEN.minusSeconds(1)))
                .extracting("errorCode").isEqualTo(ErrorCode.BOOKING_NOT_OPEN);
    }

    @Test
    void 오픈_정각부터_예매할_수_있다() {
        assertThatCode(() -> showtime.validateBookable(OPEN)).doesNotThrowAnyException();
    }

    @Test
    void 마감_1초_전까지_예매할_수_있다() {
        assertThatCode(() -> showtime.validateBookable(SHOW.minusHours(1).minusSeconds(1))).doesNotThrowAnyException();
    }

    @Test
    void 공연_1시간_전_정각부터_BOOKING_CLOSED() {
        assertThatThrownBy(() -> showtime.validateBookable(SHOW.minusHours(1)))
                .extracting("errorCode").isEqualTo(ErrorCode.BOOKING_CLOSED);
    }
}
