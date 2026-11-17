package com.galpi.backend.book.entity;

/**
 * 책의 진행 상태. DB에 저장하지 않고 실효 종료일과 오늘 날짜로 계산한다.
 */
public enum BookStatus {
    IN_PROGRESS,
    COMPLETED
}
