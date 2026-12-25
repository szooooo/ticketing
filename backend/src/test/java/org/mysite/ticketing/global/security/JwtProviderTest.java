package org.mysite.ticketing.global.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mysite.ticketing.member.domain.Role;

/**
 * JwtProvider 단위 테스트 (Spring 없이 직접 생성)
 * - 테스트용 키는 진짜 키와 상관없는 고정값
 */
class JwtProviderTest {

    // 테스트 전용 키 (32바이트 이상을 Base64로). 실제 서비스 키가 아니다.
    private static final String TEST_SECRET =
            Base64.getEncoder().encodeToString("test-secret-key-for-jwt-provider-unit-test".getBytes(StandardCharsets.UTF_8));
    private static final String OTHER_SECRET =
            Base64.getEncoder().encodeToString("another-secret-key-that-attacker-might-use!".getBytes(StandardCharsets.UTF_8));

    private final JwtProvider jwtProvider = providerWith(TEST_SECRET, 1800);

    private static JwtProvider providerWith(String secret, long accessSeconds) {
        return new JwtProvider(new JwtProperties(secret, accessSeconds, 1209600));
    }

    @Test
    @DisplayName("만든 토큰을 다시 읽으면 회원 id와 권한이 그대로 나온다")
    void createAndRead() {
        String token = jwtProvider.createAccessToken(7L, Role.USER);

        assertThat(jwtProvider.validateToken(token)).isTrue();
        assertThat(jwtProvider.getMemberId(token)).isEqualTo(7L);
        assertThat(jwtProvider.getRole(token)).isEqualTo(Role.USER);
    }

    @Test
    @DisplayName("ADMIN 토큰은 ADMIN으로 읽힌다")
    void adminRole() {
        String token = jwtProvider.createAccessToken(1L, Role.ADMIN);

        assertThat(jwtProvider.getRole(token)).isEqualTo(Role.ADMIN);
    }

    @Test
    @DisplayName("토큰은 헤더.내용.서명 세 부분이고, 내용은 누구나 디코딩해서 읽을 수 있다")
    void payloadIsReadable() {
        String token = jwtProvider.createAccessToken(7L, Role.USER);

        String[] parts = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);

        assertThat(parts).hasSize(3);
        assertThat(payload).contains("\"sub\":\"7\"", "\"role\":\"USER\"");
    }

    @Test
    @DisplayName("내용의 USER를 ADMIN으로 바꾸면 서명이 맞지 않아 false")
    void tamperedPayload() {
        String token = jwtProvider.createAccessToken(7L, Role.USER);
        String[] parts = token.split("\\.");

        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        String forgedPayload = payload.replace("\"USER\"", "\"ADMIN\"");
        String forgedToken = parts[0] + "."
                + Base64.getUrlEncoder().withoutPadding().encodeToString(forgedPayload.getBytes(StandardCharsets.UTF_8))
                + "." + parts[2];   // 서명은 원래 것 그대로

        assertThat(jwtProvider.validateToken(forgedToken)).isFalse();
    }

    @Test
    @DisplayName("다른 키로 서명한 토큰은 false")
    void signedWithOtherKey() {
        String attackerToken = providerWith(OTHER_SECRET, 1800).createAccessToken(7L, Role.ADMIN);

        assertThat(jwtProvider.validateToken(attackerToken)).isFalse();
    }

    @Test
    @DisplayName("만료된 토큰은 false")
    void expired() {
        // 유효 시간을 -60초로 → 만들자마자 이미 만료
        String expiredToken = providerWith(TEST_SECRET, -60).createAccessToken(7L, Role.USER);

        assertThat(jwtProvider.validateToken(expiredToken)).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "abc", "a.b.c"})
    @DisplayName("null, 빈 문자열, 이상한 문자열은 예외 없이 false")
    void invalidFormat(String token) {
        assertThat(jwtProvider.validateToken(token)).isFalse();
    }
}
