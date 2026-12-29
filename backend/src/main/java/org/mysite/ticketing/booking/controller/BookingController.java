package org.mysite.ticketing.booking.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.mysite.ticketing.booking.dto.BookingRequest;
import org.mysite.ticketing.booking.dto.BookingResponse;
import org.mysite.ticketing.booking.service.BookingService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    /** K1. 예매 (좌석 선점) 🔑 회원. 성공하면 PENDING, 5분 안에 결제해야 한다 */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse book(@AuthenticationPrincipal Long memberId,
                                @Valid @RequestBody BookingRequest request) {
        return bookingService.book(memberId, request);
    }
}
