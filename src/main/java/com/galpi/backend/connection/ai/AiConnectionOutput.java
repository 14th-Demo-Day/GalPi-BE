package com.galpi.backend.connection.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/**
 * Claude 구조화 출력 형식. SDK가 이 record로 JSON 스키마를 만들고, 응답을 이 타입으로 바로 돌려준다.
 * 아직 검증 전 값이라 서비스에서는 EvidenceValidator를 거친 결과만 쓴다.
 */
public record AiConnectionOutput(
        @JsonPropertyDescription("서로 다른 경험의 공통점을 담은 대표 문장 1개. 한국어 1문장, '~했습니다/~왔습니다' 체")
        String sentence,
        @JsonPropertyDescription("근거 목록. 책마다 정확히 1개")
        List<Evidence> evidences) {

    public record Evidence(
            @JsonPropertyDescription("입력에 있는 pageId를 그대로")
            long pageId,
            @JsonPropertyDescription("입력에 있는 sectionKey를 그대로 (예: action)")
            String sectionKey,
            @JsonPropertyDescription("그 항목 원문에서 연속된 1문장을 글자 그대로 복사한 것. 고치거나 요약하지 않는다")
            String quote) {
    }
}
