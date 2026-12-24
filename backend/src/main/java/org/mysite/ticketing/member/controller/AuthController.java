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

        ResponseCookie cookie = ResponseCookie.from("refreshToken", result.refreshToken())
                .httpOnly(true)
                .path("/api/auth")
                .maxAge(jwtProperties.refreshTokenValiditySeconds())
                .sameSite("Lax")
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(result.response());
    }

}
