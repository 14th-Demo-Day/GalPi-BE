package com.galpi.backend.support;

import com.galpi.backend.global.security.JwtProvider;
import com.galpi.backend.user.entity.User;
import com.galpi.backend.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * API 통합 테스트 공통 설정. 테스트마다 트랜잭션을 롤백한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = ApiTestSupport.TEST_UPLOAD_DIR_PROPERTY)
@Transactional
public abstract class ApiTestSupport {

    /** 테스트 업로드 파일은 build 폴더 안에 둔다 (gradle clean으로 정리) */
    public static final String TEST_UPLOAD_DIR_PROPERTY = "galpi.file.upload-dir=build/test-uploads";

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JsonMapper jsonMapper;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected JwtProvider jwtProvider;

    @Autowired
    protected EntityManager em;

    protected User createUser(String loginId) {
        return userRepository.save(User.create(loginId, "{noop}unused"));
    }

    /** 요청에 해당 사용자의 Bearer 토큰을 붙인다. */
    protected <B extends AbstractMockHttpServletRequestBuilder<B>> B as(User user, B request) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(user.getId()));
    }

    protected String json(Object body) {
        return jsonMapper.writeValueAsString(body);
    }

    /** 벌크 삭제 등을 DB에 반영하고 영속성 컨텍스트를 비운다. */
    protected void flushAndClear() {
        em.flush();
        em.clear();
    }
}
