package org.mysite.ticketing.global.error;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mysite.ticketing.global.config.SecurityConfig;
import org.mysite.ticketing.global.security.JwtProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 예외가 docs/05_API명세.md 2-3의 공통 에러 형식으로 바뀌는지 확인한다.
 * 테스트 전용 컨트롤러(TestController)로 일부러 예외를 일으킨다.
 */
@WebMvcTest(controllers = GlobalExceptionHandlerTest.TestController.class)
@Import({SecurityConfig.class, JwtProvider.class, GlobalExceptionHandlerTest.TestController.class})
@WithMockUser   // 이 테스트는 에러 응답 형식만 본다. /api/** 는 로그인이 필요해서 가짜 로그인 사용자로 통과시킨다
class GlobalExceptionHandlerTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    @DisplayName("BusinessException → ErrorCode의 상태·코드·메시지 + details")
    void businessException() throws Exception {
        mockMvc.perform(get("/api/test/business"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("SEAT_ALREADY_TAKEN"))
                .andExpect(jsonPath("$.message").value("이미 선택된 좌석입니다."))
                .andExpect(jsonPath("$.details.seatIds[0]").value(101));
    }

    @Test
    @DisplayName("details가 없으면 응답에서 생략")
    void businessExceptionWithoutDetails() throws Exception {
        mockMvc.perform(get("/api/test/business-no-details"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SEAT_COUNT"))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("@Valid 실패 → 400 INVALID_INPUT + 필드별 메시지")
    void validation() throws Exception {
        mockMvc.perform(post("/api/test/valid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.details.fields.name").value("이름을 입력해 주세요."));
    }

    @Test
    @DisplayName("JSON 형식 오류 → 400 INVALID_INPUT")
    void malformedJson() throws Exception {
        mockMvc.perform(post("/api/test/valid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ 이건 JSON이 아님"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    @DisplayName("예상 못 한 예외 → 500, 내부 메시지는 노출하지 않음")
    void unexpected() throws Exception {
        mockMvc.perform(get("/api/test/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요."));
    }

    @Test
    @DisplayName("없는 주소 → 404 NOT_FOUND")
    void notFound() throws Exception {
        mockMvc.perform(get("/api/test/없는주소"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @RestController
    static class TestController {

        @GetMapping("/api/test/business")
        void business() {
            throw new BusinessException(ErrorCode.SEAT_ALREADY_TAKEN, Map.of("seatIds", List.of(101)));
        }

        @GetMapping("/api/test/business-no-details")
        void businessNoDetails() {
            throw new BusinessException(ErrorCode.INVALID_SEAT_COUNT);
        }

        @PostMapping("/api/test/valid")
        void valid(@RequestBody @Valid TestRequest request) {
        }

        @GetMapping("/api/test/unexpected")
        void unexpected() {
            throw new IllegalStateException("DB 비밀번호 같은 내부 정보");
        }
    }

    record TestRequest(@NotBlank(message = "이름을 입력해 주세요.") String name) {
    }
}
