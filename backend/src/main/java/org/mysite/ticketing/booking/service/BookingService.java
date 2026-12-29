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

        validateSeatCount(requested);                                               // [1] B3
        Showtime showtime = showtimeRepository.findById(request.showtimeId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        showtime.validateBookable(now);                                             // [2] B1, B2
        validateMemberLimit(memberId, showtime, requested.size(), now);             // [3] B7, [4] B4
        List<ShowtimeSeat> locked = lockAvailableSeats(showtime, requested, now);   // [5] B5, [6] B6 🔒
        return createBooking(memberId, showtime, locked, now);                      // B8 + 저장
    }

    /** [1] B3. 1~4석 */
    private void validateSeatCount(List<Long> requested) {
        if (requested.isEmpty() || requested.size() > MAX_SEATS) {
            throw new BusinessException(ErrorCode.INVALID_SEAT_COUNT);
        }
    }

    /** [3] B7 같은 회차 결제 대기 예매, [4] B4 1인 4석 (이미 가진 좌석 + 이번에 고른 좌석) */
    private void validateMemberLimit(Long memberId, Showtime showtime, int requestedCount, LocalDateTime now) {
        if (bookingRepository.existsByMemberIdAndShowtimeIdAndStatusAndExpiresAtAfter(
                memberId, showtime.getId(), BookingStatus.PENDING, now)) {
            throw new BusinessException(ErrorCode.PENDING_BOOKING_EXISTS);
        }
        long owned = bookingSeatRepository.countActiveSeats(memberId, showtime.getId(), now);
        if (owned + requestedCount > MAX_SEATS) {
            throw new BusinessException(ErrorCode.SEAT_LIMIT_EXCEEDED);
        }
    }

    /**
     * [5] B5 좌석 잠그기 🔒 (id 순서 → 데드락 방지) + [6] B6 선택 불가 좌석이 하나라도 있으면 전체 실패.
     * 통과하면 잠근 좌석들(id 순서)을 돌려준다.
     */
    private List<ShowtimeSeat> lockAvailableSeats(Showtime showtime, List<Long> requested, LocalDateTime now) {
        List<Long> seatIds = requested.stream().distinct().sorted().toList();
        List<ShowtimeSeat> locked = showtimeSeatRepository.findAllForUpdate(showtime.getId(), seatIds);
        // 같은 좌석을 두 번 보냈거나, 이 회차의 좌석이 아니면 개수가 안 맞는다
        if (seatIds.size() != requested.size() || locked.size() != requested.size()) {
            throw new BusinessException(ErrorCode.INVALID_SEAT);
        }

        List<Long> takenSeatIds = locked.stream()
                .filter(ss -> !ss.isAvailableAt(now))
                .map(ss -> ss.getSeat().getId())
                .toList();
        if (!takenSeatIds.isEmpty()) {
            throw new BusinessException(ErrorCode.SEAT_ALREADY_TAKEN, Map.of("seatIds", takenSeatIds));
        }
        return locked;
    }

    /** B8 금액은 서버가 계산 + 저장 (예매 PENDING → 좌석 HELD → 예매 좌석 기록) */
    private BookingResponse createBooking(Long memberId, Showtime showtime, List<ShowtimeSeat> locked,
                                          LocalDateTime now) {
        List<Long> seatIds = locked.stream().map(ss -> ss.getSeat().getId()).toList();   // 잠근 순서 = id 순서
        Map<Grade, Integer> priceOf = showtimePriceRepository.findByShowtimeIdIn(List.of(showtime.getId())).stream()
                .collect(Collectors.toMap(ShowtimePrice::getGrade, ShowtimePrice::getPrice));
        List<Seat> seats = seatRepository.findWithSectionByIdIn(seatIds);
        int totalPrice = seats.stream().mapToInt(seat -> priceOf.get(seat.getGrade())).sum();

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
