package com.galpi.backend.connection.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 3.2.1 책 선택. 권수(2~3권, 중복 없음)는 서비스에서 검사한다 (INVALID_BOOK_COUNT).
 */
public record ConnectionCreateRequest(
        @NotNull(message = "연결할 책을 선택해주세요.") List<Long> bookIds) {

    public List<Long> distinctBookIds() {
        return bookIds.stream().distinct().toList();
    }
}
