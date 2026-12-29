package org.mysite.ticketing.booking.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.mysite.ticketing.booking.domain.Booking;
import org.mysite.ticketing.booking.domain.BookingSeat;
import org.mysite.ticketing.booking.domain.BookingStatus;
import org.mysite.ticketing.booking.domain.ShowtimeSeat;
import org.mysite.ticketing.booking.dto.BookingRequest;
import org.mysite.ticketing.booking.dto.BookingResponse;
import org.mysite.ticketing.booking.dto.BookingResponse.SeatLine;
import org.mysite.ticketing.booking.repository.BookingRepository;
import org.mysite.ticketing.booking.repository.BookingSeatRepository;
import org.mysite.ticketing.booking.repository.ShowtimeSeatRepository;
import org.mysite.ticketing.global.error.BusinessException;
import org.mysite.ticketing.global.error.ErrorCode;
import org.mysite.ticketing.member.domain.Member;
import org.mysite.ticketing.member.repository.MemberRepository;
import org.mysite.ticketing.performance.domain.Showtime;
import org.mysite.ticketing.performance.domain.ShowtimePrice;
import org.mysite.ticketing.performance.repository.ShowtimePriceRepository;
import org.mysite.ticketing.performance.repository.ShowtimeRepository;
import org.mysite.ticketing.venue.domain.Grade;
import org.mysite.ticketing.venue.domain.Seat;
import org.mysite.ticketing.venue.repository.SeatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookingService {

    private static final int MAX_SEATS = 4;

    private final BookingRepository bookingRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final ShowtimeSeatRepository showtimeSeatRepository;
    private final ShowtimeRepository showtimeRepository;
    private final ShowtimePriceRepository showtimePriceRepository;
    private final SeatRepository seatRepository;
    private final MemberRepository memberRepository;

    /**
     * K1. 예매 (좌석 선점). 검사 순서는 docs/05_API명세.md K1 표 그대로.
     * 잠금은 커밋할 때 풀린다 → 이 메서드 전체가 하나의 트랜잭션이어야 한다.
     */
    @Transactional
    public BookingResponse book(Long memberId, BookingRequest request) {
        LocalDateTime now = LocalDateTime.now();
        List<Long> requested = request.seatIds();

        // [1] B3. 1~4석
        if (requested.size()>MAX_SEATS || requested.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_SEAT_COUNT);
        }

        Showtime showtime = showtimeRepository.findById(request.showtimeId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        // [2] B1. 예매 오픈 전이면 실패
        if ( now.isBefore(showtime.getBookingOpenAt()) ) {
            throw new BusinessException(ErrorCode.BOOKING_NOT_OPEN);
        }
        // [2] B2. 공연 1시간 전부터 마감 (딱 1시간 전 '정각'도 마감)
        if ( !now.isBefore(showtime.getShowAt().minusHours(1))) {
            throw new BusinessException(ErrorCode.BOOKING_CLOSED);
        }

        // [3] B7. 같은 회차에 결제 대기(PENDING) 중인 예매가 있으면 실패
        if (bookingRepository.existsByMemberIdAndShowtimeIdAndStatusAndExpiresAtAfter(
                memberId, showtime.getId(), BookingStatus.PENDING, now)) {
            throw new BusinessException(ErrorCode.PENDING_BOOKING_EXISTS);
        }

        // [4] B4. 이미 가진 좌석 + 이번에 고른 좌석이 4석을 넘으면 실패
        long owned = bookingSeatRepository.countActiveSeats(memberId, showtime.getId(), now);
        if ( owned+requested.size()>MAX_SEATS ) {
            throw new BusinessException(ErrorCode.SEAT_LIMIT_EXCEEDED);
        }

        // [5] B5. 좌석 잠그기 🔒 (id 순서로) → 이 회차의 좌석이 아니거나, 같은 좌석을 두 번 보냈으면 개수가 안 맞는다
        List<Long> seatIds = requested.stream().distinct().sorted().toList();
        List<ShowtimeSeat> locked = showtimeSeatRepository.findAllForUpdate(showtime.getId(), seatIds);
        if (seatIds.size() != requested.size() || locked.size() != requested.size() ) {
            throw new BusinessException(ErrorCode.INVALID_SEAT);
        }

        // [6] B6. 하나라도 선택 불가면 '전체' 실패 + 어떤 좌석인지 알려 주기
        List<Long> takenSeatIds = locked.stream()
                .filter(ss -> !ss.isAvailableAt(now) )
                .map(ss -> ss.getSeat().getId())
                .toList();
        if (!takenSeatIds.isEmpty()) {
            throw new BusinessException(ErrorCode.SEAT_ALREADY_TAKEN, Map.of("seatIds", takenSeatIds));
        }

        // B8. 금액은 서버가 계산: 좌석 등급별 가격의 합
        Map<Grade, Integer> priceOf = showtimePriceRepository.findByShowtimeIdIn(List.of(showtime.getId())).stream()
                .collect(Collectors.toMap(ShowtimePrice::getGrade, ShowtimePrice::getPrice));
        List<Seat> seats = seatRepository.findWithSectionByIdIn(seatIds);
        int totalPrice = seats.stream().mapToInt(seat -> priceOf.get(seat.getGrade())).sum();

        // 저장: 예매(PENDING) → 좌석 선점(HELD) → 예매 좌석 기록
        Member member = memberRepository.getReferenceById(memberId);
        Booking booking = bookingRepository.save(Booking.create(member, showtime, totalPrice, now));
        for (ShowtimeSeat showtimeSeat : locked) {
            showtimeSeat.hold(booking, now);
        }
        bookingSeatRepository.saveAll(seats.stream()
                .map(seat -> BookingSeat.create(booking, seat, priceOf.get(seat.getGrade())))
                .toList());

        List<SeatLine> lines = seats.stream()
                .map(seat -> SeatLine.of(seat, priceOf.get(seat.getGrade())))
                .toList();
        return BookingResponse.of(booking, lines);
    }
}
