package org.mysite.ticketing.booking.repository;

import org.mysite.ticketing.venue.domain.Grade;

/** 회차·등급별 남은 좌석 수 (공연 상세용) */
public record RemainingSeatRow(Long showtimeId, Grade grade, Long remaining) {
}
