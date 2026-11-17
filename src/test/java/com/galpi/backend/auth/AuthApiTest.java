package com.galpi.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.galpi.backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private UserRepository userRepository;

    // ===== 회원가입 =====

    @Test
    void 회원가입하면_201과_userId를_돌려주고_비밀번호는_해시로_저장된다() throws Exception {
        signup("galpi01", "pass1234!")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("CREATED"))
                .andExpect(jsonPath("$.message").value("회원가입이 완료되었습니다."))
                .andExpect(jsonPath("$.data.userId").isNumber());

        String stored = userRepository.findByLoginId("galpi01").orElseThrow().getPassword();
        assertThat(stored).isNotEqualTo("pass1234!").startsWith("$2");
    }

    @Test
    void 이미_사용_중인_아이디면_409_DUPLICATE_LOGIN_ID() throws Exception {
        signup("galpi01", "pass1234!").andExpect(status().isCreated());

        signup("galpi01", "other5678@")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_LOGIN_ID"));
    }

    @Test
    void 비밀번호_규칙_위반이면_400_INVALID_PASSWORD_FORMAT() throws Exception {
        signup("galpi01", "abcdefgh")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PASSWORD_FORMAT"));
    }

    @Test
    void 아이디가_20자를_넘으면_400_INVALID_INPUT() throws Exception {
        signup("a".repeat(21), "pass1234!")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void 아이디가_비어_있으면_400_INVALID_INPUT() throws Exception {
        signup("  ", "pass1234!")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    // ===== 로그인 =====

    @Test
    void 로그인하면_Bearer_토큰을_돌려준다() throws Exception {
        signup("galpi01", "pass1234!");

        login("galpi01", "pass1234!")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.accessToken").isString())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"));
    }

    @Test
    void 비밀번호가_틀리면_401_LOGIN_FAILED() throws Exception {
        signup("galpi01", "pass1234!");

        login("galpi01", "wrong1234!")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("LOGIN_FAILED"))
                .andExpect(jsonPath("$.message").value("아이디 또는 비밀번호를 확인해주세요."));
    }

    @Test
    void 없는_아이디도_같은_401_LOGIN_FAILED() throws Exception {
        login("nobody", "pass1234!")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("LOGIN_FAILED"));
    }

    // ===== 로그아웃·인증 =====

    @Test
    void 토큰이_있으면_로그아웃할_수_있다() throws Exception {
        signup("galpi01", "pass1234!");
        String token = accessToken("galpi01", "pass1234!");

        mockMvc.perform(post("/api/auth/logout").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("로그아웃되었습니다."))
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void 토큰_없이_인증이_필요한_API를_부르면_401_UNAUTHORIZED_공통_응답() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, org.hamcrest.Matchers.startsWith("application/json")))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void 잘못된_토큰이면_401_UNAUTHORIZED() throws Exception {
        mockMvc.perform(get("/api/books").header(HttpHeaders.AUTHORIZATION, "Bearer invalid.token.value"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void 허용된_프론트_주소의_CORS_사전_요청을_통과한다() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options("/api/auth/login")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
    }

    private ResultActions signup(String loginId, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(loginId, password)));
    }

    private ResultActions login(String loginId, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(loginId, password)));
    }

    private String accessToken(String loginId, String password) throws Exception {
        String body = login(loginId, password).andReturn().getResponse().getContentAsString();
        JsonNode node = jsonMapper.readTree(body);
        return node.get("data").get("accessToken").asString();
    }

    private String json(String loginId, String password) {
        return jsonMapper.writeValueAsString(java.util.Map.of("loginId", loginId, "password", password));
    }
}
