package com.galpi.backend.book.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 책의 활동 분야. 선언 순서가 "활동 분야 순"(CATEGORY) 정렬 순서다.
 */
@Getter
@RequiredArgsConstructor
public enum Category {

    EXTERNAL("대외활동"),
    CAMPUS("교내 활동"),
    CLUB("동아리"),
    CONTEST("공모전"),
    STUDY("학습"),
    ETC("기타");

    private final String label;

    /** 로드맵에 표시되는 분야인지. ETC는 로드맵에서 제외된다. */
    public boolean isShownOnRoadmap() {
        return this != ETC;
    }
}
