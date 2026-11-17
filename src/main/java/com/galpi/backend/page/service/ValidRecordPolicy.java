package com.galpi.backend.page.service;

import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;

/**
 * 경험 연결(B)에 쓸 수 있는 "유효 기록" 기준을 한곳에 모은다.
 * 속지 작성(1.3.6)에는 최소 글자 수가 없고, 이 기준은 경험 연결에서만 쓴다.
 *
 * <p>현재 기준: 활동(ACTIVITY) 속지이고 task·action·result가 각각 앞뒤 공백을 뺀 20자 이상.
 * (디자인 문구 "같은 활동 속지의 T·A·R 항목이 각각 20자 이상이면 연결할 수 있어요")
 */
public final class ValidRecordPolicy {

    public static final int MIN_LENGTH = 20;

    private ValidRecordPolicy() {
    }

    public static boolean isValidRecord(BookPage page) {
        return page.getPageType() == PageType.ACTIVITY
                && isLongEnough(page.getTask())
                && isLongEnough(page.getAction())
                && isLongEnough(page.getResult());
    }

    private static boolean isLongEnough(String text) {
        if (text == null) {
            return false;
        }
        String trimmed = text.strip();
        return trimmed.codePointCount(0, trimmed.length()) >= MIN_LENGTH;
    }
}
