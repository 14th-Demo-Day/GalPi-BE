package com.galpi.backend.connection.ai;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 경험 연결 프롬프트. 시스템 지시는 고정(캐시·재현성), 사용자 메시지에는 선택한 책의 원문만 담는다.
 */
final class ConnectionPrompt {

    static final String SYSTEM = """
            너는 대학생이 남긴 활동 기록을 읽고, 자기소개서와 면접에 쓸 경험 문장을 제안하는 도우미다.

            입력은 사용자가 고른 책(경험) 2~3권의 속지 원문이다. 각 속지 항목에는 pageId와 sectionKey가 붙어 있다.
            서로 다른 책들에서 공통으로 드러나는 행동, 관심사, 기여 방식을 찾아 대표 문장 1개를 만든다.

            문장 규칙
            - 한국어 1문장, 120자 이내, "~했습니다" 또는 "~해 왔습니다" 체로 쓴다.
            - 원문에 있는 사실만 쓴다. 팀의 성과를 개인의 성과로, 계획을 실행으로, 추측을 사실로 바꾸지 않는다.
            - 특정 책 한 권의 이야기가 아니라, 근거로 고른 모든 책에 공통으로 해당하는 내용이어야 한다.

            근거 규칙
            - 근거는 책마다 정확히 1개다. 공통점을 보여 주는 근거를 찾을 수 없는 책은 근거에서 뺀다.
            - pageId와 sectionKey는 입력에 있는 값을 그대로 쓴다.
            - quote는 그 항목 원문에서 연속된 1문장을 글자 그대로 복사한다. 단어를 바꾸거나, 요약하거나, 떨어진 문장을 이어 붙이지 않는다.
            - quote는 150자 이내로 하고, 앞뒤에 따옴표를 붙이지 않는다.
            """;

    /** 프롬프트에 보여 줄 항목 이름 (Figma 속지 화면 기준) */
    private static final Map<String, String> SECTION_LABELS = Map.of(
            "situation", "S 어떤 상황이었는지",
            "task", "T 내가 맡은 역할",
            "action", "A 실제로 한 행동",
            "result", "R 결과 + 배운 점",
            "motive", "생각의 계기",
            "discovery", "새롭게 알게 된 점",
            "idea", "번뜩인 아이디어",
            "etc", "기타",
            "memo", "메모");

    private ConnectionPrompt() {
    }

    /** 사용자 메시지에 JSON으로 넣을 원문 구조 */
    static List<Map<String, Object>> toInput(List<SourceBook> books) {
        return books.stream()
                .map(book -> {
                    Map<String, Object> bookMap = new LinkedHashMap<>();
                    bookMap.put("bookTitle", book.title());
                    bookMap.put("pages", book.pages().stream().map(ConnectionPrompt::toPage).toList());
                    return bookMap;
                })
                .toList();
    }

    private static Map<String, Object> toPage(SourceBook.SourcePage page) {
        Map<String, Object> pageMap = new LinkedHashMap<>();
        pageMap.put("pageId", page.pageId());
        pageMap.put("pageType", page.pageType().getLabel());
        pageMap.put("sections", page.content().entrySet().stream()
                .map(entry -> Map.of(
                        "sectionKey", entry.getKey(),
                        "label", SECTION_LABELS.getOrDefault(entry.getKey(), entry.getKey()),
                        "text", entry.getValue()))
                .toList());
        return pageMap;
    }
}
