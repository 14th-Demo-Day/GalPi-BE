package com.galpi.backend.page.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 속지 유형. 생성 후 변경할 수 없다.
 */
@Getter
@RequiredArgsConstructor
public enum PageType {

    ACTIVITY("활동"),
    INSIGHT("인사이트"),
    MEMO("자유 메모");

    private final String label;
}
