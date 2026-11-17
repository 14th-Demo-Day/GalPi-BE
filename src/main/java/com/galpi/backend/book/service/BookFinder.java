package com.galpi.backend.book.service;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.repository.BookRepository;
import com.galpi.backend.global.error.BusinessException;
import com.galpi.backend.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 책 조회 + 소유자 확인. 책·속지·로드맵 서비스가 함께 쓴다.
 */
@Component
@RequiredArgsConstructor
public class BookFinder {

    private final BookRepository bookRepository;

    /** 없으면 404 BOOK_NOT_FOUND, 다른 사람의 책이면 403 FORBIDDEN */
    public Book getOwnedBook(Long userId, Long bookId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BOOK_NOT_FOUND));
        if (!book.isOwnedBy(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return book;
    }
}
