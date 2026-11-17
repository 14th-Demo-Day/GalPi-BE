package com.galpi.backend.page.dto;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** 1.4.1 속지 목록 (2열 축소판) */
public record PageListResponse(
        Long bookId,
        String bookTitle,
        LocalDate activityStartDate,
        LocalDate activityEndDate,
        int pageCount,
        List<PageSummary> pages) {

    public static PageListResponse of(Book book, List<BookPage> pages) {
        return new PageListResponse(book.getId(), book.getTitle(), book.getStartDate(), book.getEndDate(),
                pages.size(), pages.stream().map(PageSummary::from).toList());
    }

    /** 축소판 한 장. content는 1.3.1과 같고, 말줄임은 프론트에서 처리한다. */
    public record PageSummary(
            Long pageId,
            PageType pageType,
            int pageNo,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            Map<String, String> content) {

        public static PageSummary from(BookPage page) {
            return new PageSummary(page.getId(), page.getPageType(), page.getPageNo(),
                    page.getCreatedAt(), page.getUpdatedAt(), page.getContent());
        }
    }
}
