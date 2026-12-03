package com.galpi.backend.connection.ai;

import com.galpi.backend.connection.entity.ExperienceConnection;
import com.galpi.backend.global.error.BusinessException;
import com.galpi.backend.global.error.ErrorCode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * AI 응답을 그대로 믿지 않고 원문과 대조한다.
 *
 * <ul>
 *   <li>pageId·sectionKey가 보낸 원문에 실제로 있는지</li>
 *   <li>quote가 그 항목 원문에 글자 그대로 들어 있는지 (공백·줄바꿈만 정규화)</li>
 *   <li>책마다 1개만 남기고, 서로 다른 책 2권 이상에서 근거가 나왔는지 (3.2.1 → 아니면 INSUFFICIENT_EVIDENCE)</li>
 * </ul>
 * 통과한 근거의 quote는 사용자 원문에서 잘라 온 값으로 바꿔 저장한다 (AI가 공백을 바꿨어도 원문 그대로).
 */
public final class EvidenceValidator {

    public static final int MIN_BOOKS = 2;
    public static final int QUOTE_MIN_LENGTH = 5;
    public static final int QUOTE_MAX_LENGTH = 150;

    private EvidenceValidator() {
    }

    /**
     * @return 검증을 통과한 문장과 근거 (근거는 입력한 책 순서)
     * @throws AiGenerationException 문장이 비었거나 너무 길 때 (AI 형식 오류)
     * @throws BusinessException     INSUFFICIENT_EVIDENCE: 서로 다른 두 책에서 원문과 맞는 근거를 못 찾았을 때
     */
    public static ValidatedConnection validate(AiConnectionOutput output, List<SourceBook> books) {
        String sentence = output == null || output.sentence() == null ? "" : output.sentence().strip();
        if (sentence.isEmpty() || length(sentence) > ExperienceConnection.SENTENCE_MAX_LENGTH) {
            throw new AiGenerationException("AI가 만든 문장이 비어 있거나 너무 깁니다.");
        }

        Map<Long, SourceLocation> locations = indexPages(books);
        Map<Long, ValidatedEvidence> firstByBook = new LinkedHashMap<>();
        List<AiConnectionOutput.Evidence> evidences = output.evidences() == null ? List.of() : output.evidences();

        for (AiConnectionOutput.Evidence evidence : evidences) {
            SourceLocation location = locations.get(evidence.pageId());
            if (location == null || firstByBook.containsKey(location.bookId())) {
                continue; // 보내지 않은 속지거나, 이미 이 책의 근거가 있음
            }
            String original = location.page().content().get(evidence.sectionKey());
            String quote = matchInOriginal(original, evidence.quote());
            if (quote != null) {
                firstByBook.put(location.bookId(),
                        new ValidatedEvidence(location.bookId(), evidence.pageId(), evidence.sectionKey(), quote));
            }
        }

        if (firstByBook.size() < MIN_BOOKS) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_EVIDENCE);
        }

        List<ValidatedEvidence> ordered = new ArrayList<>();
        for (SourceBook book : books) {
            ValidatedEvidence evidence = firstByBook.get(book.bookId());
            if (evidence != null) {
                ordered.add(evidence);
            }
        }
        return new ValidatedConnection(sentence, ordered);
    }

    /** 원문에 들어 있으면 정규화한 quote를, 아니면 null */
    static String matchInOriginal(String original, String quote) {
        if (original == null || quote == null) {
            return null;
        }
        String normalizedQuote = normalize(stripQuotes(quote));
        int length = length(normalizedQuote);
        if (length < QUOTE_MIN_LENGTH || length > QUOTE_MAX_LENGTH) {
            return null;
        }
        return normalize(original).contains(normalizedQuote) ? normalizedQuote : null;
    }

    /** 연속 공백·줄바꿈을 공백 하나로 */
    static String normalize(String text) {
        return text.replaceAll("\\s+", " ").strip();
    }

    /** AI가 붙였을 수 있는 앞뒤 따옴표 제거 */
    private static String stripQuotes(String text) {
        return text.strip().replaceAll("^[\"'“”‘’「」『』]+|[\"'“”‘’「」『』]+$", "");
    }

    private static int length(String text) {
        return text.codePointCount(0, text.length());
    }

    private static Map<Long, SourceLocation> indexPages(List<SourceBook> books) {
        Map<Long, SourceLocation> locations = new LinkedHashMap<>();
        for (SourceBook book : books) {
            for (SourceBook.SourcePage page : book.pages()) {
                locations.put(page.pageId(), new SourceLocation(Objects.requireNonNull(book.bookId()), page));
            }
        }
        return locations;
    }

    private record SourceLocation(Long bookId, SourceBook.SourcePage page) {
    }

    /** 검증을 통과한 결과 */
    public record ValidatedConnection(String sentence, List<ValidatedEvidence> evidences) {
    }

    /** 검증을 통과한 근거 1개 */
    public record ValidatedEvidence(Long bookId, Long pageId, String sectionKey, String quote) {
    }
}
