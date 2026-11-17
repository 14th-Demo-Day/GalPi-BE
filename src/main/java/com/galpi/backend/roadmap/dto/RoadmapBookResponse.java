package com.galpi.backend.roadmap.dto;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.BookStatus;
import com.galpi.backend.book.entity.Category;
import java.time.LocalDate;

/** 2.1.3 책 상세 패널 (2.4.1 공용) */
public record RoadmapBookResponse(
        Long bookId,
        String title,
        Category category,
        BookStatus status,
        LocalDate startDate,
        LocalDate endDate,
        long pageCount) {

    public static RoadmapBookResponse of(Book book, BookStatus status, long pageCount) {
        return new RoadmapBookResponse(book.getId(), book.getTitle(), book.getCategory(), status,
                book.getStartDate(), book.getEndDate(), pageCount);
    }
}
