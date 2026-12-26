package org.mysite.ticketing.performance.repository;

/** 공연별 헤드라이너 이름 (공연 목록 조립용, 쿼리 결과를 바로 담는 상자) */
public record HeadlinerRow(Long performanceId, String name) {
}
