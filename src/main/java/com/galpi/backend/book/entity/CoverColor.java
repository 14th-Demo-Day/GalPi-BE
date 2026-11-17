package com.galpi.backend.book.entity;

import java.util.random.RandomGenerator;

/**
 * 책 표지 색. 책을 만들 때 랜덤으로 정해 저장하고 이후에는 바꾸지 않는다.
 * 실제 색 코드는 프론트에서 정한다 (디자인이 바뀌어도 DB 값은 그대로 쓸 수 있게).
 */
public enum CoverColor {

    /** 진한 초록 */
    GREEN,
    /** 연한 회녹색 */
    SAGE,
    /** 아이보리 */
    CREAM;

    private static final CoverColor[] VALUES = values();

    public static CoverColor random(RandomGenerator random) {
        return VALUES[random.nextInt(VALUES.length)];
    }
}
