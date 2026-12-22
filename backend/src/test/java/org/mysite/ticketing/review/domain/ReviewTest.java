package org.mysite.ticketing.review.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mysite.ticketing.global.error.BusinessException;
import org.mysite.ticketing.global.error.ErrorCode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReviewTest {

    @ParameterizedTest   // 같은 테스트를 값만 바꿔서 여러 번 실행
    @ValueSource(ints = {1, 3, 5})
    void 별점이_1에서_5_사이면_리뷰를_만들_수_있다(int rating) {
        Review review = Review.create(null, null, rating, "좋았어요");

        assertThat(review.getRating()).isEqualTo(rating);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 6, -1})
    void 별점이_범위를_벗어나면_예외가_발생한다(int rating) {
        assertThatThrownBy(() -> Review.create(null, null, rating, "좋았어요"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @Test
    void 수정하면_별점과_내용이_바뀐다() {
        Review review = Review.create(null, null, 3, "보통");

        review.update(5, "다시 생각해 보니 최고");

        assertThat(review.getRating()).isEqualTo(5);
        assertThat(review.getContent()).isEqualTo("다시 생각해 보니 최고");
    }

    @Test
    void 잘못된_별점으로_수정하면_예외가_발생하고_값은_그대로다() {
        Review review = Review.create(null, null, 3, "보통");

        assertThatThrownBy(() -> review.update(0, "바꿀래"))
                .isInstanceOf(BusinessException.class);

        assertThat(review.getRating()).isEqualTo(3);
        assertThat(review.getContent()).isEqualTo("보통");
    }
}
