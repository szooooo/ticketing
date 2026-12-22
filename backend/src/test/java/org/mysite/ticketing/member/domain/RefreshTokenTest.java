package org.mysite.ticketing.member.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class RefreshTokenTest {

    private static final LocalDateTime EXPIRES_AT = LocalDateTime.of(2027, 3, 15, 12, 0);

    @Test
    void 만료_시각_전이면_만료가_아니다() {
        RefreshToken token = RefreshToken.create(null, "hash", EXPIRES_AT);

        assertThat(token.isExpired(EXPIRES_AT.minusSeconds(1))).isFalse();
    }

    @Test
    void 만료_시각이_되면_만료다() {
        RefreshToken token = RefreshToken.create(null, "hash", EXPIRES_AT);

        assertThat(token.isExpired(EXPIRES_AT)).isTrue();
        assertThat(token.isExpired(EXPIRES_AT.plusDays(1))).isTrue();
    }
}
