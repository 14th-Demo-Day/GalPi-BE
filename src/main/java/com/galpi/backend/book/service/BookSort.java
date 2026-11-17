package com.galpi.backend.book.service;

import com.galpi.backend.book.entity.Book;
import java.util.Comparator;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 1.1 책장 정렬 기준. 기준값이 같으면 bookId로 순서를 고정한다.
 */
@Getter
@RequiredArgsConstructor
public enum BookSort {

    /** 최신순: 활동 시작일 내림차순, 같으면 id 내림차순 */
    LATEST(Comparator.comparing(Book::getStartDate).reversed()
            .thenComparing(Book::getId, Comparator.reverseOrder())),

    /** 오래된 순: 활동 시작일 오름차순, 같으면 id 오름차순 */
    OLDEST(Comparator.comparing(Book::getStartDate)
            .thenComparing(Book::getId)),

    /** 활동 분야 순: Category 선언 순서, 같은 분야 안에서는 LATEST */
    CATEGORY(Comparator.comparing(Book::getCategory)
            .thenComparing(Book::getStartDate, Comparator.reverseOrder())
            .thenComparing(Book::getId, Comparator.reverseOrder()));

    private final Comparator<Book> comparator;
}
