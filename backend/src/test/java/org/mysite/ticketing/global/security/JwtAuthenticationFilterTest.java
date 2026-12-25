package org.mysite.ticketing.global.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mysite.ticketing.member.domain.Role;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * JwtAuthenticationFilter 단위 테스트
 * - 가짜 요청(MockHttpServletRequest)에 헤더를 넣고 필터를 통과시킨 뒤
 *   SecurityContext에 "팔찌"가 채워졌는지, 다음 필터로 넘어갔는지 확인한다.
 */
class JwtAuthenticationFilterTest {

    private static final String TEST_SECRET =
            Base64.getEncoder().encodeToString("test-secret-key-for-jwt-provider-unit-test".getBytes(StandardCharsets.UTF_8));

    private final JwtProvider jwtProvider = new JwtProvider(new JwtProperties(TEST_SECRET, 1800, 1209600));
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtProvider);

    @AfterEach
    void clearContext() {
        // 테스트끼리 팔찌가 섞이지 않게 매번 비운다
        SecurityContextHolder.clearContext();
    }

    /** 헤더를 넣은 요청으로 필터를 통과시키고, 다음 필터로 넘어갔는지 확인 */
    private void runFilter(String authorizationHeader) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (authorizationHeader != null) {
            request.addHeader("Authorization", authorizationHeader);
        }
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        // 결과와 상관없이 항상 다음 필터로 넘겨야 한다
        assertThat(chain.getRequest()).as("filterChain.doFilter가 호출되어야 한다").isNotNull();
    }

    @Test
    @DisplayName("올바른 토큰이면 팔찌에 회원 id와 ROLE_USER가 담긴다")
    void validToken() throws Exception {
        String token = jwtProvider.createAccessToken(7L, Role.USER);

        runFilter("Bearer " + token);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).as("팔찌가 채워져야 한다").isNotNull();
        assertThat(auth.getPrincipal()).isEqualTo(7L);
        assertThat(auth.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_USER");
        assertThat(auth.isAuthenticated()).isTrue();
    }

    @Test
    @DisplayName("ADMIN 토큰이면 ROLE_ADMIN")
    void adminToken() throws Exception {
        String token = jwtProvider.createAccessToken(1L, Role.ADMIN);

        runFilter("Bearer " + token);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_ADMIN");
    }

    @Test
    @DisplayName("Authorization 헤더가 없으면 팔찌 없이 통과")
    void noHeader() throws Exception {
        runFilter(null);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Bearer abc.def.ghi", "Bearer ", "Basic dXNlcjpwYXNz", "eyJhbGciOiJIUzI1NiJ9"})
    @DisplayName("가짜 토큰이나 Bearer 형식이 아니면 예외 없이 팔찌 없이 통과")
    void invalidHeader(String header) throws Exception {
        runFilter(header);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
