package com.galpi.backend.book.dto;

import com.galpi.backend.book.entity.Category;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * 4개 필드를 모두 받는다. 안 보낸 값과 null을 구분할 수 없어서 부분 수정은 하지 않는다.
 *
 * @param endDate null이면 종료일 없음("선택 안 함")으로 저장
 */
public record BookUpdateRequest(
        String title,
        @NotNull(message = "시작일을 선택해주세요.") LocalDate startDate,
        LocalDate endDate,
        @NotNull(message = "카테고리를 선택해주세요.") Category category) {
}
