package com.galpi.backend.connection.ai;

import java.util.List;

/**
 * 경험 연결 문장 생성기. 실제 구현은 ClaudeSentenceGenerator, 테스트에서는 정해진 답을 주는 가짜로 바꾼다.
 */
public interface SentenceGenerator {

    /**
     * @param books 선택한 책 2~3권의 원문
     * @return 검증 전 AI 응답
     * @throws AiGenerationException AI 호출 실패·시간 초과·거절·형식 오류
     */
    AiConnectionOutput generate(List<SourceBook> books);
}
