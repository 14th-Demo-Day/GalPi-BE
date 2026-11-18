package com.galpi.backend.connection.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredMessage;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.StructuredOutputConfig;
import com.anthropic.models.messages.StructuredTextBlock;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

/**
 * Claude로 경험 연결 문장을 만든다.
 *
 * <p>구조화 출력(AiConnectionOutput)으로 JSON 형식을 강제하고, effort는 medium으로 둔다
 * (문장 1개 + 근거 고르기라 깊은 추론보다 응답 속도가 중요하다).
 * API 키가 없으면 클라이언트를 만들지 않고, 호출 시 AiGenerationException을 던진다 (로컬·테스트에서도 앱은 뜬다).
 */
@Slf4j
@Component
public class ClaudeSentenceGenerator implements SentenceGenerator {

    private static final long MAX_TOKENS = 16_000L;

    private final AiProperties properties;
    private final JsonMapper jsonMapper;
    private final AnthropicClient client;

    public ClaudeSentenceGenerator(AiProperties properties, JsonMapper jsonMapper) {
        this.properties = properties;
        this.jsonMapper = jsonMapper;
        this.client = properties.hasApiKey()
                ? AnthropicOkHttpClient.builder()
                        .apiKey(properties.apiKey())
                        .timeout(properties.timeout())
                        .maxRetries(2)
                        .build()
                : null;
        if (client == null) {
            log.warn("ANTHROPIC_API_KEY가 없어 경험 연결 문장 생성을 사용할 수 없습니다.");
        }
    }

    @Override
    public AiConnectionOutput generate(List<SourceBook> books) {
        if (client == null) {
            throw new AiGenerationException("AI API 키가 설정되지 않았습니다.");
        }

        StructuredMessageCreateParams<AiConnectionOutput> params = MessageCreateParams.builder()
                .model(properties.model())
                .maxTokens(MAX_TOKENS)
                .system(ConnectionPrompt.SYSTEM)
                .outputConfig(StructuredOutputConfig.<AiConnectionOutput>builder()
                        .format(AiConnectionOutput.class)
                        .effort(OutputConfig.Effort.MEDIUM)
                        .build())
                .addUserMessage("다음 기록에서 경험 연결 문장과 근거를 찾아 주세요.\n\n"
                        + jsonMapper.writeValueAsString(ConnectionPrompt.toInput(books)))
                .build();

        StructuredMessage<AiConnectionOutput> response;
        try {
            response = client.messages().create(params);
        } catch (RuntimeException e) {
            throw new AiGenerationException("Claude API 호출에 실패했습니다.", e);
        }

        StopReason stopReason = response.stopReason().orElse(null);
        if (StopReason.REFUSAL.equals(stopReason)) {
            throw new AiGenerationException("AI가 요청을 거절했습니다: " + response.stopDetails());
        }
        if (StopReason.MAX_TOKENS.equals(stopReason)) {
            throw new AiGenerationException("AI 응답이 길이 제한으로 잘렸습니다.");
        }

        return response.content().stream()
                .flatMap(block -> block.text().stream())
                .map(StructuredTextBlock::text)
                .findFirst()
                .orElseThrow(() -> new AiGenerationException("AI 응답에 결과가 없습니다."));
    }

    @PreDestroy
    void close() {
        if (client != null) {
            client.close();
        }
    }
}
