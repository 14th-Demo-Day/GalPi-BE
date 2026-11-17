package com.galpi.backend.global.error;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.galpi.backend.global.common.ApiResponse;
import com.galpi.backend.global.config.JacksonConfig;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// 예외 → 응답 변환만 확인하므로 시큐리티 필터는 끈다 (인증 동작은 AuthApiTest에서 확인)
@WebMvcTest(GlobalExceptionHandlerTest.TestController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({JacksonConfig.class, GlobalExceptionHandlerTest.TestController.class})
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void 성공_응답은_공통_형식이고_날짜는_통일된_형식이다() throws Exception {
        mockMvc.perform(get("/test/ok"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"success":true,"code":"OK","message":"요청이 성공했습니다.",
                         "data":{"date":"2026-11-11","dateTime":"2026-11-11T14:30:00"}}
                        """, org.springframework.test.json.JsonCompareMode.STRICT))
                // 필드 순서: success → code → message → data
                .andExpect(content().string(containsString("{\"success\":true,\"code\":\"OK\",\"message\"")));
    }

    @Test
    void 비즈니스_예외는_에러코드의_상태와_코드로_변환된다() throws Exception {
        mockMvc.perform(get("/test/business"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("BOOK_NOT_FOUND"))
                .andExpect(content().string(containsString("\"data\":null")));
    }

    @Test
    void Valid_검증_실패는_400_INVALID_INPUT이고_필드명을_포함한다() throws Exception {
        mockMvc.perform(post("/test/valid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"startDate\":\"2026-09-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.message").value(containsString("title")));
    }

    @Test
    void 잘못된_날짜_형식은_400_INVALID_INPUT이다() throws Exception {
        mockMvc.perform(post("/test/valid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"책\",\"startDate\":\"2026/09/01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void 필수_쿼리_파라미터_누락은_400_INVALID_INPUT이다() throws Exception {
        mockMvc.perform(get("/test/param"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.message").value(containsString("year")));
    }

    @Test
    void 쿼리_파라미터_타입_오류는_400_INVALID_INPUT이다() throws Exception {
        mockMvc.perform(get("/test/param").param("year", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void 예상하지_못한_예외는_500_INTERNAL_SERVER_ERROR이다() throws Exception {
        mockMvc.perform(get("/test/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_SERVER_ERROR"));
    }

    @Test
    void 업로드_용량_설정을_넘으면_413_FILE_TOO_LARGE() throws Exception {
        mockMvc.perform(get("/test/too-large"))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.code").value("FILE_TOO_LARGE"));
    }

    @Test
    void 없는_주소는_404_공통_응답이다() throws Exception {
        mockMvc.perform(get("/test/nowhere"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @RestController
    static class TestController {

        record DateDto(LocalDate date, LocalDateTime dateTime) {
        }

        record CreateRequest(@NotBlank String title, @NotNull LocalDate startDate) {
        }

        @GetMapping("/test/ok")
        ApiResponse<DateDto> ok() {
            return ApiResponse.ok(new DateDto(
                    LocalDate.of(2026, 11, 11),
                    LocalDateTime.of(2026, 11, 11, 14, 30, 0, 123_456_789)));
        }

        @GetMapping("/test/business")
        ApiResponse<Void> business() {
            throw new BusinessException(ErrorCode.BOOK_NOT_FOUND);
        }

        @PostMapping("/test/valid")
        ApiResponse<Void> valid(@Valid @RequestBody CreateRequest request) {
            return ApiResponse.ok(null);
        }

        @GetMapping("/test/param")
        ApiResponse<Integer> param(@RequestParam int year) {
            return ApiResponse.ok(year);
        }

        @GetMapping("/test/too-large")
        ApiResponse<Void> tooLarge() {
            throw new org.springframework.web.multipart.MaxUploadSizeExceededException(10L * 1024 * 1024);
        }

        @GetMapping("/test/unexpected")
        ApiResponse<Void> unexpected() {
            throw new IllegalStateException("boom");
        }
    }
}
