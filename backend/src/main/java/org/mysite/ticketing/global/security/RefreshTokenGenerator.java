package org.mysite.ticketing.global.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

/**
 * Refresh Token 만들기·해시하기
 * - Refresh Token은 JWT가 아니라 그냥 긴 랜덤 문자열이다. 진짜인지는 DB(refresh_token)에 있는지로 판단한다.
 * - DB에는 원문 대신 SHA-256 해시를 저장한다 → DB가 털려도 그 값으로는 재발급을 받을 수 없다.
 * - BCrypt가 아니라 SHA-256인 이유: 같은 입력이면 항상 같은 해시가 나와야 "WHERE token_hash = ?"로 찾을 수 있다.
 *   (BCrypt는 솔트 때문에 매번 달라서 검색이 안 된다. 랜덤 32바이트라 대입 공격 걱정도 없다.)
 */
@Component
public class RefreshTokenGenerator {

    private static final int TOKEN_BYTES = 32;   // 256비트

    private final SecureRandom secureRandom = new SecureRandom();

    /** 쿠키로 보낼 원문 토큰 (URL에 안전한 Base64, 43글자) */
    public String generate() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** DB에 저장·검색할 해시 (16진수 64글자) */
    public String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256을 쓸 수 없습니다.", e);   // 모든 자바에 있어서 실제로는 안 일어남
        }
    }
}
