package org.mysite.ticketing.member.service;

import lombok.RequiredArgsConstructor;
import org.mysite.ticketing.global.error.BusinessException;
import org.mysite.ticketing.global.error.ErrorCode;
import org.mysite.ticketing.global.security.JwtProperties;
import org.mysite.ticketing.global.security.JwtProvider;
import org.mysite.ticketing.global.security.RefreshTokenGenerator;
import org.mysite.ticketing.member.domain.Member;
import org.mysite.ticketing.member.domain.RefreshToken;
import org.mysite.ticketing.member.dto.LoginRequest;
import org.mysite.ticketing.member.dto.LoginResponse;
import org.mysite.ticketing.member.dto.SignupRequest;
import org.mysite.ticketing.member.dto.SignupResponse;
import org.mysite.ticketing.member.repository.MemberRepository;
import org.mysite.ticketing.member.repository.RefreshTokenRepository;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenGenerator refreshTokenGenerator;

    private final JwtProperties jwtProperties;

    @Transactional
    public SignupResponse signup(SignupRequest request) {
        if (memberRepository.existsByEmail(request.email())) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }

        String encodedPassword = passwordEncoder.encode(request.password());

        Member member = Member.create(request.email(), encodedPassword, request.name(), request.phone());
        memberRepository.save(member);

        return SignupResponse.from(member);
    }

    @Transactional
    public LoginResult login(LoginRequest request) {
        Member member = memberRepository.findByEmail(request.email())
                .orElseThrow(() -> new BusinessException(ErrorCode.LOGIN_FAILED));

        if (member.isWithdrawn() || !passwordEncoder.matches(request.password(), member.getPassword())) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }

        return issueTokens(member);
    }

    private LoginResult issueTokens(Member member) {
        String accessToken = jwtProvider.createAccessToken(member.getId(), member.getRole());

        String refreshToken = refreshTokenGenerator.generate();
        LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(jwtProperties.refreshTokenValiditySeconds());
        refreshTokenRepository.save(
                RefreshToken.create(member, refreshTokenGenerator.hash(refreshToken), expiresAt));

        LoginResponse response = new LoginResponse(accessToken, LoginResponse.MemberInfo.from(member));
        return new LoginResult(response, refreshToken);
    }

    @Transactional
    public LoginResult refresh(String refreshToken) {
        if (refreshToken == null) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        RefreshToken saved = refreshTokenRepository.findByTokenHash(refreshTokenGenerator.hash(refreshToken))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_TOKEN));
        Member member = saved.getMember();

        if (saved.isExpired(LocalDateTime.now()) || member.isWithdrawn()) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        refreshTokenRepository.delete(saved);

        return issueTokens(saved.getMember());
    }

    private ResponseCookie refreshTokenCookie(String value, long maxAgeSeconds) {
        return ResponseCookie.from("refreshToken", value)
                .httpOnly(true)
                .path("/api/auth")
                .maxAge(maxAgeSeconds)
                .sameSite("Lax")
                .build();
    }

    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken == null) {
            return;
        }

        refreshTokenRepository.findByTokenHash(refreshTokenGenerator.hash(refreshToken))
                .ifPresent(refreshTokenRepository::delete);

    }
}
