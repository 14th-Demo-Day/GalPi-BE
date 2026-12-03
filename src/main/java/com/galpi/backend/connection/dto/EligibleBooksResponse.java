package com.galpi.backend.connection.dto;

import com.galpi.backend.book.dto.BookSummaryResponse;
import com.galpi.backend.book.entity.Book;

import java.util.List;

/**
 * 3.1.1 연결 가능한 책. 표지는 메인 책장과 같게 그리도록 책장 응답(BookSummaryResponse)을 그대로 쓴다.
 *
 * @param canConnect false면 '경험 연결 / 01 기본'의 조건 안내 화면
 */
public record EligibleBooksResponse(boolean canConnect, int eligibleCount, List<BookSummaryResponse> books) {

    public static final int MIN_BOOKS = 2;

    public static EligibleBooksResponse of(List<Book> books) {
        return new EligibleBooksResponse(
                books.size() >= MIN_BOOKS,
                books.size(),
                books.stream().map(BookSummaryResponse::from).toList());
    }
}
