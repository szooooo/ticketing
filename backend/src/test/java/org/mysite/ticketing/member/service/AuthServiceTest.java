package org.mysite.ticketing.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mysite.ticketing.global.error.BusinessException;
import org.mysite.ticketing.global.error.ErrorCode;
import org.mysite.ticketing.global.security.JwtProperties;
import org.mysite.ticketing.global.security.JwtProvider;
import org.mysite.ticketing.global.security.RefreshTokenGenerator;
import org.mysite.ticketing.member.domain.Member;
import org.mysite.ticketing.member.domain.RefreshToken;
import org.mysite.ticketing.member.domain.Role;
import org.mysite.ticketing.member.dto.LoginRequest;
import org.mysite.ticketing.member.dto.SignupRequest;
import org.mysite.ticketing.member.repository.MemberRepository;
import org.mysite.ticketing.member.repository.RefreshTokenRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * AuthService 단위 테스트
 * - DB 대신 가짜 Repository(Mock)를 쓴다: "save가 불렸나?", "무엇을 저장하려 했나?"를 확인
 * - PasswordEncoder, JwtProvider, RefreshTokenGenerator는 진짜를 쓴다
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String TEST_SECRET =
            Base64.getEncoder().encodeToString("test-secret-key-for-jwt-provider-unit-test".getBytes(StandardCharsets.UTF_8));
    private static final long REFRESH_SECONDS = 1209600;   // 14일

    @Mock
    MemberRepository memberRepository;

    @Mock
    RefreshTokenRepository refreshTokenRepository;

    PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    JwtProperties jwtProperties = new JwtProperties(TEST_SECRET, 1800, REFRESH_SECONDS);
    JwtProvider jwtProvider = new JwtProvider(jwtProperties);
    RefreshTokenGenerator refreshTokenGenerator = new RefreshTokenGenerator();

    AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(memberRepository, passwordEncoder, jwtProvider,
                refreshTokenRepository, refreshTokenGenerator, jwtProperties);
    }

    @Nested
    @DisplayName("회원가입")
    class Signup {

        private final SignupRequest request =
                new SignupRequest("user@test.com", "abcd1234", "홍길동", "010-1234-5678");

        /** 이메일이 이미 있는지/없는지를 가짜 Repository에 알려 둔다 (existsByEmail, findByEmail 어느 쪽을 써도 되게) */
        private void emailExists(boolean exists) {
            lenient().when(memberRepository.existsByEmail("user@test.com")).thenReturn(exists);
            lenient().when(memberRepository.findByEmail("user@test.com"))
                    .thenReturn(exists ? Optional.of(Member.create("user@test.com", "x", "기존", null)) : Optional.empty());
        }

        @Test
        @DisplayName("회원가입하면 DB에 저장(save)한다")
        void signupSaves() {
            emailExists(false);

            authService.signup(request);

            verify(memberRepository).save(any(Member.class));
        }

        @Test
        @DisplayName("저장되는 비밀번호는 원문이 아니라 BCrypt 해시이고, matches로 확인된다")
        void passwordIsHashed() {
            emailExists(false);

            authService.signup(request);

            ArgumentCaptor<Member> captor = ArgumentCaptor.forClass(Member.class);
            verify(memberRepository).save(captor.capture());
            Member saved = captor.getValue();

            assertThat(saved.getPassword()).isNotEqualTo("abcd1234");
            assertThat(passwordEncoder.matches("abcd1234", saved.getPassword())).isTrue();
            assertThat(saved.getEmail()).isEqualTo("user@test.com");
            assertThat(saved.getName()).isEqualTo("홍길동");
            assertThat(saved.getRole()).isEqualTo(Role.USER);
        }

        @Test
        @DisplayName("이미 가입된 이메일이면 DUPLICATE_EMAIL(409), 저장하지 않는다 (M1)")
        void duplicateEmail() {
            emailExists(true);

            assertThatThrownBy(() -> authService.signup(request))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.DUPLICATE_EMAIL);

            verify(memberRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("로그인")
    class Login {

        private Member member;

        @BeforeEach
        void saveMember() {
            member = Member.create("user@test.com", passwordEncoder.encode("abcd1234"), "홍길동", null);
            ReflectionTestUtils.setField(member, "id", 7L);   // DB에 저장된 것처럼 id 넣기
        }

        @Test
        @DisplayName("성공: Access Token에 회원 id·권한이 담기고, 응답에 회원 정보가 들어간다")
        void success() {
            when(memberRepository.findByEmail("user@test.com")).thenReturn(Optional.of(member));

            LoginResult result = authService.login(new LoginRequest("user@test.com", "abcd1234"));

            String accessToken = result.response().accessToken();
            assertThat(jwtProvider.validateToken(accessToken)).isTrue();
            assertThat(jwtProvider.getMemberId(accessToken)).isEqualTo(7L);
            assertThat(jwtProvider.getRole(accessToken)).isEqualTo(Role.USER);

            assertThat(result.response().member().id()).isEqualTo(7L);
            assertThat(result.response().member().name()).isEqualTo("홍길동");
            assertThat(result.response().member().role()).isEqualTo(Role.USER);
        }

        @Test
        @DisplayName("성공: DB에는 Refresh Token 원문이 아니라 해시가 14일 만료로 저장된다")
        void refreshTokenSavedAsHash() {
            when(memberRepository.findByEmail("user@test.com")).thenReturn(Optional.of(member));
            LocalDateTime before = LocalDateTime.now();

            LoginResult result = authService.login(new LoginRequest("user@test.com", "abcd1234"));

            ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
            verify(refreshTokenRepository).save(captor.capture());
            RefreshToken saved = captor.getValue();

            assertThat(result.refreshToken()).isNotBlank();
            assertThat(saved.getTokenHash())
                    .isNotEqualTo(result.refreshToken())                         // 원문 X
                    .isEqualTo(refreshTokenGenerator.hash(result.refreshToken())); // 해시 O
            assertThat(saved.getMember()).isSameAs(member);
            assertThat(saved.getExpiresAt())
                    .isAfterOrEqualTo(before.plusSeconds(REFRESH_SECONDS))
                    .isBefore(before.plusSeconds(REFRESH_SECONDS + 60));
        }

        @Test
        @DisplayName("없는 이메일 → LOGIN_FAILED")
        void unknownEmail() {
            when(memberRepository.findByEmail("nobody@test.com")).thenReturn(Optional.empty());

            assertLoginFailed(new LoginRequest("nobody@test.com", "abcd1234"));
        }

        @Test
        @DisplayName("틀린 비밀번호 → LOGIN_FAILED (없는 이메일과 같은 에러)")
        void wrongPassword() {
            when(memberRepository.findByEmail("user@test.com")).thenReturn(Optional.of(member));

            assertLoginFailed(new LoginRequest("user@test.com", "wrong1234"));
        }

        @Test
        @DisplayName("탈퇴 회원 → 비밀번호가 맞아도 LOGIN_FAILED (M3)")
        void withdrawnMember() {
            member.withdraw();
            when(memberRepository.findByEmail("user@test.com")).thenReturn(Optional.of(member));

            assertLoginFailed(new LoginRequest("user@test.com", "abcd1234"));
        }

        private void assertLoginFailed(LoginRequest request) {
            assertThatThrownBy(() -> authService.login(request))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.LOGIN_FAILED);

            verify(refreshTokenRepository, never()).save(any());   // 실패하면 토큰을 발급하지 않는다
        }
    }

    @Nested
    @DisplayName("재발급")
    class Refresh {

        private Member member;
        private final String oldToken = "old-refresh-token-from-cookie";

        @BeforeEach
        void saveMember() {
            member = Member.create("user@test.com", "x", "홍길동", null);
            ReflectionTestUtils.setField(member, "id", 7L);
        }

        /** DB에 oldToken의 해시가 저장돼 있는 상태를 만든다 */
        private RefreshToken savedToken(LocalDateTime expiresAt) {
            RefreshToken saved = RefreshToken.create(member, refreshTokenGenerator.hash(oldToken), expiresAt);
            when(refreshTokenRepository.findByTokenHash(refreshTokenGenerator.hash(oldToken))).thenReturn(Optional.of(saved));
            return saved;
        }

        @Test
        @DisplayName("성공: 옛 토큰은 삭제하고(회전) 새 Access·새 Refresh를 발급한다")
        void successRotates() {
            RefreshToken old = savedToken(LocalDateTime.now().plusDays(1));

            LoginResult result = authService.refresh(oldToken);

            verify(refreshTokenRepository).delete(old);                       // 옛 회원증은 명단에서 삭제
            ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
            verify(refreshTokenRepository).save(captor.capture());            // 새 회원증 저장
            assertThat(result.refreshToken()).isNotEqualTo(oldToken);
            assertThat(captor.getValue().getTokenHash()).isEqualTo(refreshTokenGenerator.hash(result.refreshToken()));

            assertThat(jwtProvider.getMemberId(result.response().accessToken())).isEqualTo(7L);
            assertThat(result.response().member().name()).isEqualTo("홍길동");   // 새로고침 후 이름 복구용
        }

        @Test
        @DisplayName("쿠키가 없으면 INVALID_TOKEN")
        void noCookie() {
            assertInvalidToken(null);
        }

        @Test
        @DisplayName("DB에 없는 토큰(가짜, 로그아웃함, 이미 회전됨)이면 INVALID_TOKEN")
        void unknownToken() {
            when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.empty());

            assertInvalidToken("fake-token");
        }

        @Test
        @DisplayName("만료된 토큰이면 INVALID_TOKEN")
        void expired() {
            savedToken(LocalDateTime.now().minusSeconds(1));

            assertInvalidToken(oldToken);
        }

        @Test
        @DisplayName("탈퇴 회원이면 INVALID_TOKEN")
        void withdrawn() {
            savedToken(LocalDateTime.now().plusDays(1));
            member.withdraw();

            assertInvalidToken(oldToken);
        }

        private void assertInvalidToken(String token) {
            assertThatThrownBy(() -> authService.refresh(token))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_TOKEN);

            verify(refreshTokenRepository, never()).save(any());   // 실패하면 새로 발급하지 않는다
        }
    }

    @Nested
    @DisplayName("로그아웃")
    class Logout {

        private final String cookieToken = "refresh-token-from-cookie";

        @Test
        @DisplayName("쿠키의 토큰을 해시해서 찾아 DB에서 삭제한다 → 그 토큰으로는 더 이상 재발급 불가")
        void deletesSavedToken() {
            Member member = Member.create("user@test.com", "x", "홍길동", null);
            RefreshToken saved = RefreshToken.create(member, refreshTokenGenerator.hash(cookieToken), LocalDateTime.now().plusDays(1));
            lenient().when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.empty());
            lenient().when(refreshTokenRepository.findByTokenHash(refreshTokenGenerator.hash(cookieToken))).thenReturn(Optional.of(saved));

            authService.logout(cookieToken);

            verify(refreshTokenRepository).delete(saved);
        }

        @Test
        @DisplayName("쿠키가 없어도 에러 없이 끝난다")
        void noCookie() {
            authService.logout(null);

            verify(refreshTokenRepository, never()).delete(any());
        }

        @Test
        @DisplayName("이미 지워진 토큰이어도 에러 없이 끝난다 (로그아웃 버튼 두 번)")
        void alreadyDeleted() {
            when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.empty());

            authService.logout(cookieToken);

            verify(refreshTokenRepository, never()).delete(any());
        }
    }
}
