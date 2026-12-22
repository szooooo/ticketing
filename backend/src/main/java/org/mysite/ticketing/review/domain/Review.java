package org.mysite.ticketing.review.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.mysite.ticketing.global.common.BaseTimeEntity;
import org.mysite.ticketing.global.error.BusinessException;
import org.mysite.ticketing.global.error.ErrorCode;
import org.mysite.ticketing.member.domain.Member;
import org.mysite.ticketing.performance.domain.Performance;

/**
 * 리뷰 (docs/03_ERD.md - review)
 * 별점 1~5 검사(R3)는 엔티티가 직접 한다. 어디서 만들든(API, 관리자, 테스트, 샘플 데이터) 항상 올바른 값만 갖게 하기 위해서다.
 * "관람한 공연만 작성 가능"(R1)은 예매 내역을 조회해야 하므로 Service에서 검사한다.
 */
@Entity
@Getter
@Table(name = "review",
        uniqueConstraints = @UniqueConstraint(columnNames = {"member_id", "performance_id"}))   // R2: 회원당 공연 하나에 리뷰 1개
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Review extends BaseTimeEntity {

    private static final int MIN_RATING = 1;
    private static final int MAX_RATING = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performance_id", nullable = false)
    private Performance performance;

    @Column(nullable = false)
    private int rating;

    @Column(length = 500)
    private String content;

    public static Review create(Member member, Performance performance, int rating, String content) {
        validateRating(rating);              // 잘못된 별점이면 객체를 아예 만들지 않는다
        Review review = new Review();
        review.member = member;
        review.performance = performance;
        review.rating = rating;
        review.content = content;
        return review;
    }

    public void update(int rating, String content) {
        validateRating(rating);              // 수정할 때도 같은 규칙
        this.rating = rating;
        this.content = content;
    }

    public boolean isWrittenBy(Long memberId) {   // R4: 본인 리뷰인지 (수정·삭제 권한 검사용)
        return member.getId().equals(memberId);
    }

    private static void validateRating(int rating) {
        if (rating < MIN_RATING || rating > MAX_RATING) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }
}
