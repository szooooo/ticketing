package org.mysite.ticketing.global.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mysite.ticketing.global.security.JwtProvider;
import org.mysite.ticketing.health.HealthController;
import org.mysite.ticketing.member.domain.Role;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * SecurityConfig 권한 규칙 테스트 (docs/05_API명세.md 4장의 🌐 / 🔑 / 👑)
 * - 아직 진짜 Controller가 없어서, 같은 주소를 가진 가짜 Controller로 확인한다.
 * - 토큰은 실제 JwtProvider로 만들고, 실제 JwtAuthenticationFilter를 통과한다.
 */
@WebMvcTest(controllers = {HealthController.class, SecurityAccessTest.FakeController.class})
@Import({SecurityConfig.class, JwtProvider.class, SecurityAccessTest.FakeController.class})
class SecurityAccessTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JwtProvider jwtProvider;

    private String bearer(Role role) {
        return "Bearer " + jwtProvider.createAccessToken(7L, role);
    }

    // ===== 🌐 누구나 =====

    @Test
    @DisplayName("🌐 토큰 없이 헬스 체크 → 200")
    void healthIsPublic() throws Exception {
        mockMvc.perform(get("/api/health")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("🌐 토큰 없이 공연 목록·상세·리뷰 목록(GET) → 200")
    void performanceGetIsPublic() throws Exception {
        mockMvc.perform(get("/api/performances")).andExpect(status().isOk());
        mockMvc.perform(get("/api/performances/1")).andExpect(status().isOk());
        mockMvc.perform(get("/api/performances/1/reviews")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("🌐 토큰 없이 로그인(POST) → 200")
    void loginIsPublic() throws Exception {
        mockMvc.perform(post("/api/auth/login")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("🌐 토큰 없이 로그아웃(POST) → 200 (Access Token이 만료돼도 로그아웃 가능)")
    void logoutIsPublic() throws Exception {
        mockMvc.perform(post("/api/auth/logout")).andExpect(status().isOk());
    }

    // ===== 🔑 회원 =====

    @Test
    @DisplayName("🔑 토큰 없이 내 예매 목록 → 401 UNAUTHORIZED")
    void memberApiWithoutToken() throws Exception {
        mockMvc.perform(get("/api/bookings/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("🔑 가짜 토큰으로 내 예매 목록 → 401")
    void memberApiWithFakeToken() throws Exception {
        mockMvc.perform(get("/api/bookings/me").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("🔑 USER 토큰으로 내 예매 목록 → 200")
    void memberApiWithToken() throws Exception {
        mockMvc.perform(get("/api/bookings/me").header("Authorization", bearer(Role.USER)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("🔑 같은 주소라도 리뷰 작성(POST)은 토큰 없으면 401")
    void reviewPostNeedsLogin() throws Exception {
        mockMvc.perform(post("/api/performances/1/reviews"))
                .andExpect(status().isUnauthorized());
    }

    // ===== 👑 관리자 =====

    @Test
    @DisplayName("👑 USER 토큰으로 관리자 매출 → 403 FORBIDDEN")
    void adminApiWithUserToken() throws Exception {
        mockMvc.perform(get("/api/admin/sales").header("Authorization", bearer(Role.USER)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    @DisplayName("👑 ADMIN 토큰으로 관리자 매출 → 200")
    void adminApiWithAdminToken() throws Exception {
        mockMvc.perform(get("/api/admin/sales").header("Authorization", bearer(Role.ADMIN)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("👑 토큰 없이 관리자 매출 → 403이 아니라 401 (누구인지부터 모름)")
    void adminApiWithoutToken() throws Exception {
        mockMvc.perform(get("/api/admin/sales"))
                .andExpect(status().isUnauthorized());
    }

    /** 실제 Controller가 생기기 전까지 주소만 흉내 내는 가짜 Controller */
    @RestController
    static class FakeController {
        @GetMapping({"/api/performances", "/api/performances/{id}", "/api/performances/{id}/reviews"})
        String performances() { return "ok"; }

        @PostMapping("/api/performances/{id}/reviews")
        String writeReview() { return "ok"; }

        @PostMapping("/api/auth/login")
        String login() { return "ok"; }

        @PostMapping("/api/auth/logout")
        String logout() { return "ok"; }

        @GetMapping("/api/bookings/me")
        String myBookings() { return "ok"; }

        @GetMapping("/api/admin/sales")
        String sales() { return "ok"; }
    }
}
