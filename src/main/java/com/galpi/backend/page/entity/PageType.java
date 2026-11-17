package com.galpi.backend.page.entity;

import java.util.List;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 속지 유형. 생성 후 변경할 수 없다.
 * {@code fields}는 유형별로 쓰는 내용 필드 이름(응답 content의 키)이며 선언 순서가 화면 순서다.
 */
@Getter
@RequiredArgsConstructor
public enum PageType {

    ACTIVITY("활동", List.of("situation", "task", "action", "result")),
    INSIGHT("인사이트", List.of("motive", "discovery", "idea", "etc")),
    MEMO("자유 메모", List.of("memo"));

    private final String label;
    private final List<String> fields;

    public boolean hasField(String field) {
        return fields.contains(field);
    }
}
