package org.mysite.ticketing.global.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RefreshTokenGeneratorTest {

    private final RefreshTokenGenerator generator = new RefreshTokenGenerator();

    @Test
    @DisplayName("만들 때마다 다른 43글자 토큰")
    void generateIsRandom() {
        String a = generator.generate();
        String b = generator.generate();

        assertThat(a).hasSize(43).isNotEqualTo(b);
    }

    @Test
    @DisplayName("같은 토큰의 해시는 항상 같고(검색 가능), 원문과 다르다")
    void hashIsStable() {
        String token = generator.generate();

        assertThat(generator.hash(token))
                .isEqualTo(generator.hash(token))
                .isNotEqualTo(token)
                .hasSize(64);
    }
}
