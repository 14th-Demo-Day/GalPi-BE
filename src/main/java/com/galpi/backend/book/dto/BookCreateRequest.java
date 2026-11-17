package com.galpi.backend.book.dto;

import com.galpi.backend.book.entity.Category;
import com.galpi.backend.page.entity.PageType;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * 책 이름 길이·기간 규칙은 Book 엔티티가 검사한다 (INVALID_TITLE_LENGTH, INVALID_DATE_RANGE).
 *
 * @param endDate 시작일만 선택하면 null
 */
public record BookCreateRequest(
        String title,
        @NotNull(message = "시작일을 선택해주세요.") LocalDate startDate,
        LocalDate endDate,
        @NotNull(message = "카테고리를 선택해주세요.") Category category,
        @NotNull(message = "첫 속지 유형을 선택해주세요.") PageType firstPageType) {
}
