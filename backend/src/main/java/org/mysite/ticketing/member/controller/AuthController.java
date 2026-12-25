package org.mysite.ticketing.member.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.mysite.ticketing.global.security.JwtProperties;
import org.mysite.ticketing.member.dto.LoginRequest;
import org.mysite.ticketing.member.dto.LoginResponse;
import org.mysite.ticketing.member.dto.SignupRequest;
import org.mysite.ticketing.member.dto.SignupResponse;
import org.mysite.ticketing.member.service.AuthService;
import org.mysite.ticketing.member.service.LoginResult;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final JwtProperties jwtProperties;

    @PostMapping("/signup")
    public ResponseEntity<SignupResponse> signup(@Valid @RequestBody SignupRequest request) {
        SignupResponse response = authService.signup(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResult result = authService.login(request);

        ResponseCookie cookie = refreshTokenCookie(result.refreshToken(), jwtProperties.refreshTokenValiditySeconds());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(result.response());
    }

    /** A4. Access Token 재발급: 쿠키의 Refresh Token으로 새 Access + 새 Refresh(회전) */
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @CookieValue(name = "refreshToken", required = false) String refreshToken) {
        LoginResult result = authService.refresh(refreshToken);

        ResponseCookie cookie = refreshTokenCookie(result.refreshToken(), jwtProperties.refreshTokenValiditySeconds());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(result.response());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = "refreshToken", required = false) String refreshToken) {
        authService.logout(refreshToken);

        ResponseCookie cookie = refreshTokenCookie("", 0);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .build();
    }

    /** Refresh Token 쿠키 (로그인·재발급: 14일, 로그아웃: 0으로 지우기) */
    private ResponseCookie refreshTokenCookie(String value, long maxAgeSeconds) {

        return ResponseCookie.from("refreshToken", value)
                .httpOnly(true)               // JS로 못 읽음 (XSS 대비)
                .path("/api/auth")            // /api/auth/** 요청에만 실림
                .maxAge(maxAgeSeconds)
                .sameSite("Lax")              // 다른 사이트의 POST에는 안 실림 (CSRF 대비)
                .build();
    }
}
