package com.galpi.backend.book.dto;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.Category;
import com.galpi.backend.book.entity.CoverColor;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 1.1 책장 목록의 책 한 권 */
public record BookSummaryResponse(
        Long bookId,
        String title,
        Category category,
        CoverColor coverColor,
        LocalDate startDate,
        LocalDate endDate,
        LocalDateTime createdAt) {

    public static BookSummaryResponse from(Book book) {
        return new BookSummaryResponse(book.getId(), book.getTitle(), book.getCategory(), book.getCoverColor(),
                book.getStartDate(), book.getEndDate(), book.getCreatedAt());
    }
}
