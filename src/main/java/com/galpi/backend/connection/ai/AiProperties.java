package com.galpi.backend.connection.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Claude API 설정 (application.yml의 galpi.ai).
 *
 * @param apiKey  ANTHROPIC_API_KEY 환경변수. 비어 있으면 문장 생성이 AI_GENERATION_FAILED로 실패한다
 * @param model   기본 claude-opus-5-5 (GALPI_AI_MODEL로 변경)
 * @param timeout 한 번 호출의 최대 대기 시간
 */
@ConfigurationProperties("galpi.ai")
public record AiProperties(String apiKey, String model, Duration timeout) {

    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }
}
