package org.mysite.ticketing.review.repository;

/** 공연별 평균 평점·리뷰 수 (공연 목록·상세용) */
public record RatingSummary(Long performanceId, Double averageRating, Long reviewCount) {
}
