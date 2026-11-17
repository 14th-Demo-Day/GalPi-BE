package com.galpi.backend.book.service;

import com.galpi.backend.book.dto.BookCreateRequest;
import com.galpi.backend.book.dto.BookCreateResponse;
import com.galpi.backend.book.dto.BookDetailResponse;
import com.galpi.backend.book.dto.BookSummaryResponse;
import com.galpi.backend.book.dto.BookUpdateRequest;
import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.repository.BookRepository;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.repository.BookPageRepository;
import com.galpi.backend.user.entity.User;
import com.galpi.backend.user.repository.UserRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookService {

    private static final int FIRST_PAGE_NO = 1;

    private final BookRepository bookRepository;
    private final BookPageRepository bookPageRepository;
    private final UserRepository userRepository;
    private final BookFinder bookFinder;
    private final BookDeleter bookDeleter;

    /** 1.1 책장 조회·정렬. CATEGORY는 enum 선언 순서라 DB로 정렬할 수 없어서 메모리에서 정렬한다. */
    public List<BookSummaryResponse> getBooks(Long userId, BookSort sort) {
        return bookRepository.findAllByUserId(userId).stream()
                .sorted(sort.getComparator())
                .map(BookSummaryResponse::from)
                .toList();
    }

    /** 1.2 새 책 만들기. 책과 첫 빈 속지(pageNo=1)를 한 트랜잭션에서 만든다. */
    @Transactional
    public BookCreateResponse createBook(Long userId, BookCreateRequest request) {
        User user = userRepository.getReferenceById(userId);
        Book book = bookRepository.save(Book.create(user, request.title(), request.category(),
                request.startDate(), request.endDate()));
        BookPage firstPage = bookPageRepository.save(
                BookPage.createEmpty(book, request.firstPageType(), FIRST_PAGE_NO));
        return new BookCreateResponse(book.getId(), firstPage.getId());
    }

    /** 1.5.1 책 정보 조회 */
    public BookDetailResponse getBook(Long userId, Long bookId) {
        Book book = bookFinder.getOwnedBook(userId, bookId);
        return BookDetailResponse.of(book, bookPageRepository.countByBookId(bookId));
    }

    /** 1.5.1 책 정보 수정 */
    @Transactional
    public BookDetailResponse updateBook(Long userId, Long bookId, BookUpdateRequest request) {
        Book book = bookFinder.getOwnedBook(userId, bookId);
        book.update(request.title(), request.category(), request.startDate(), request.endDate());
        return BookDetailResponse.of(book, bookPageRepository.countByBookId(bookId));
    }

    /** 1.5.1 책 삭제. 속지·첨부도 함께 삭제한다. */
    @Transactional
    public void deleteBook(Long userId, Long bookId) {
        bookFinder.getOwnedBook(userId, bookId);
        bookDeleter.deleteBooks(List.of(bookId));
    }
}
