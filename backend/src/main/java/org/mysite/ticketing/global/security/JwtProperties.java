package org.mysite.ticketing.global.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * application.yml / application-local.yml 의 app.jwt.* 값
 * - secret: 서명용 비밀 키 (Base64). application-local.yml 에만 둔다.
 * - accessTokenValiditySeconds: Access Token 유효 시간 (초)
 * - refreshTokenValiditySeconds: Refresh Token 유효 시간 (초)
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        String secret,
        long accessTokenValiditySeconds,
        long refreshTokenValiditySeconds
) {
}
