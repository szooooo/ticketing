package org.mysite.ticketing.booking.domain;

import org.junit.jupiter.api.Test;
import org.mysite.ticketing.global.error.BusinessException;
import org.mysite.ticketing.global.error.ErrorCode;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * ShowtimeSeat 상태 변경 단위 테스트.
 * 좌석 상태만 확인하므로 회원·회차·좌석 같은 연관 객체는 null로 둔다.
 */
class ShowtimeSeatTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2027, 3, 1, 20, 0);

    private Booking newBooking() {
        return Booking.create(null, null, 165000, NOW);
    }

    @Test
    void 새로_만든_좌석은_AVAILABLE이고_예매가_없다() {
        // when
        ShowtimeSeat seat = ShowtimeSeat.create(null, null);

        // then
        assertThat(seat.getStatus()).isEqualTo(ShowtimeSeatStatus.AVAILABLE);
        assertThat(seat.getBooking()).isNull();
        assertThat(seat.getHeldUntil()).isNull();
    }

    @Test
    void 선점하면_HELD가_되고_예매와_만료_시각이_저장된다() {
        // given
        ShowtimeSeat seat = ShowtimeSeat.create(null, null);
        Booking booking = newBooking();

        // when
        seat.hold(booking, NOW);

        // then
        assertThat(seat.getStatus()).isEqualTo(ShowtimeSeatStatus.HELD);
        assertThat(seat.getBooking()).isSameAs(booking);
        assertThat(seat.getHeldUntil()).isEqualTo(NOW.plusMinutes(5));
    }

    @Test
    void 이미_선점된_좌석을_다시_선점하면_예외가_발생한다() {
        // given
        ShowtimeSeat seat = ShowtimeSeat.create(null, null);
        Booking bookingA = newBooking();
        Booking bookingB = newBooking();
        seat.hold(bookingA, NOW);

        // when & then
        assertThatThrownBy(() -> seat.hold(bookingB, NOW))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.SEAT_ALREADY_TAKEN);

        // 실패한 뒤에도 좌석은 여전히 A의 것이어야 한다
        assertThat(seat.getBooking()).isSameAs(bookingA);
    }

    @Test
    void 판매된_좌석을_선점하면_예외가_발생한다() {
        // given
        ShowtimeSeat seat = ShowtimeSeat.create(null, null);
        seat.hold(newBooking(), NOW);
        seat.sell();

        // when & then
        assertThatThrownBy(() -> seat.hold(newBooking(), NOW))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void 선점한_좌석을_판매하면_SOLD가_되고_예매는_유지된다() {
        // given
        ShowtimeSeat seat = ShowtimeSeat.create(null, null);
        Booking booking = newBooking();
        seat.hold(booking, NOW);

        // when
        seat.sell();

        // then
        assertThat(seat.getStatus()).isEqualTo(ShowtimeSeatStatus.SOLD);
        assertThat(seat.getBooking()).isSameAs(booking);
        assertThat(seat.getHeldUntil()).isNull();
    }

    @Test
    void 선점하지_않은_좌석을_판매하면_예외가_발생한다() {
        // given
        ShowtimeSeat seat = ShowtimeSeat.create(null, null);

        // when & then
        assertThatThrownBy(seat::sell)
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_BOOKING_STATUS);
    }

    @Test
    void 선점을_풀면_AVAILABLE이_되고_예매와_만료_시각이_비워진다() {
        // given
        ShowtimeSeat seat = ShowtimeSeat.create(null, null);
        seat.hold(newBooking(), NOW);

        // when
        seat.release();

        // then
        assertThat(seat.getStatus()).isEqualTo(ShowtimeSeatStatus.AVAILABLE);
        assertThat(seat.getBooking()).isNull();
        assertThat(seat.getHeldUntil()).isNull();
    }

    @Test
    void 판매된_좌석을_취소하면_다시_선점할_수_있다() {
        // given
        ShowtimeSeat seat = ShowtimeSeat.create(null, null);
        seat.hold(newBooking(), NOW);
        seat.sell();

        // when
        seat.release();
        Booking next = newBooking();
        seat.hold(next, NOW);

        // then
        assertThat(seat.getStatus()).isEqualTo(ShowtimeSeatStatus.HELD);
        assertThat(seat.getBooking()).isSameAs(next);
    }

    @Test
    void 빈_좌석을_release하면_예외가_발생한다() {
        // given
        ShowtimeSeat seat = ShowtimeSeat.create(null, null);

        // when & then
        assertThatThrownBy(seat::release)
                .isInstanceOf(BusinessException.class);
    }

    // ===== isAvailableAt: 규칙 E2 (조회 시 판단) =====
    // newBooking()은 NOW(20:00)에 만들어서 heldUntil = 20:05

    @Test
    void 빈_좌석은_선택_가능하다() {
        ShowtimeSeat seat = ShowtimeSeat.create(null, null);

        assertThat(seat.isAvailableAt(NOW)).isTrue();
    }

    @Test
    void 결제_중인_HELD_좌석은_선택_불가다() {
        ShowtimeSeat seat = ShowtimeSeat.create(null, null);
        seat.hold(newBooking(), NOW);                                   // 20:05까지 선점

        assertThat(seat.isAvailableAt(NOW.plusMinutes(3))).isFalse();   // 20:03: 아직 결제 중
    }

    @Test
    void 선점_시간이_지난_HELD_좌석은_선택_가능하다() {
        ShowtimeSeat seat = ShowtimeSeat.create(null, null);
        seat.hold(newBooking(), NOW);

        assertThat(seat.isAvailableAt(NOW.plusMinutes(6))).isTrue();    // 20:06: 결제 안 하고 떠남
    }

    @Test
    void 선점_마감_시각_정각에는_이미_끝난_것으로_본다() {
        ShowtimeSeat seat = ShowtimeSeat.create(null, null);
        seat.hold(newBooking(), NOW);

        assertThat(seat.isAvailableAt(NOW.plusMinutes(5))).isTrue();    // 20:05:00 정각
    }

    @Test
    void 판매된_좌석은_선택_불가다() {
        ShowtimeSeat seat = ShowtimeSeat.create(null, null);
        seat.hold(newBooking(), NOW);
        seat.sell();

        assertThat(seat.isAvailableAt(NOW.plusDays(1))).isFalse();      // 하루가 지나도 SOLD는 SOLD
    }
}
