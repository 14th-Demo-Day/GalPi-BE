package com.galpi.backend.book.dto;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.Category;
import java.time.LocalDate;

/** 1.5.1 책 정보 조회·수정 응답 */
public record BookDetailResponse(
        Long bookId,
        String title,
        LocalDate startDate,
        LocalDate endDate,
        Category category,
        long pageCount) {

    public static BookDetailResponse of(Book book, long pageCount) {
        return new BookDetailResponse(book.getId(), book.getTitle(), book.getStartDate(), book.getEndDate(),
                book.getCategory(), pageCount);
    }
}
