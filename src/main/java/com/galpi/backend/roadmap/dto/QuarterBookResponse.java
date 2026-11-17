package com.galpi.backend.roadmap.dto;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.Category;
import java.time.LocalDate;

/** 2.2.2 분기별 조회·검색 목록의 책 한 권 */
public record QuarterBookResponse(Long bookId, String title, Category category, LocalDate startDate,
                                  LocalDate endDate) {

    public static QuarterBookResponse from(Book book) {
        return new QuarterBookResponse(book.getId(), book.getTitle(), book.getCategory(), book.getStartDate(),
                book.getEndDate());
    }
}
