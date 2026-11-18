package com.galpi.backend.export.document;

import java.util.Map;

/** 속지 항목 키 → 문서에 쓸 항목 이름 (Figma 속지 화면 기준) */
public final class PageFieldLabels {

    private static final Map<String, String> LABELS = Map.of(
            "situation", "S  어떤 상황이었는지",
            "task", "T  내가 맡은 역할",
            "action", "A  실제로 한 행동",
            "result", "R  결과 + 배운 점",
            "motive", "생각의 계기",
            "discovery", "새롭게 알게 된 점",
            "idea", "번뜩인 아이디어",
            "etc", "기타",
            "memo", "메모");

    private PageFieldLabels() {
    }

    public static String of(String field) {
        return LABELS.getOrDefault(field, field);
    }
}