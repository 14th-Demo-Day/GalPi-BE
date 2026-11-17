package com.galpi.backend.book.controller;

import com.galpi.backend.book.dto.BookCreateRequest;
import com.galpi.backend.book.dto.BookCreateResponse;
import com.galpi.backend.book.dto.BookDetailResponse;
import com.galpi.backend.book.dto.BookSummaryResponse;
import com.galpi.backend.book.dto.BookUpdateRequest;
import com.galpi.backend.book.service.BookService;
import com.galpi.backend.book.service.BookSort;
import com.galpi.backend.global.common.ApiResponse;
import com.galpi.backend.global.security.LoginUser;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    /** 1.1 책장 조회·정렬 */
    @GetMapping
    public ApiResponse<List<BookSummaryResponse>> getBooks(
            @LoginUser Long userId,
            @RequestParam(defaultValue = "LATEST") BookSort sort) {
        return ApiResponse.ok(bookService.getBooks(userId, sort));
    }

    /** 1.2 새 책 만들기 */
    @PostMapping
    public ResponseEntity<ApiResponse<BookCreateResponse>> createBook(
            @LoginUser Long userId,
            @Valid @RequestBody BookCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("책이 생성되었습니다.", bookService.createBook(userId, request)));
    }

    /** 1.5.1 책 정보 조회 */
    @GetMapping("/{bookId}")
    public ApiResponse<BookDetailResponse> getBook(@LoginUser Long userId, @PathVariable Long bookId) {
        return ApiResponse.ok(bookService.getBook(userId, bookId));
    }

    /** 1.5.1 책 정보 수정 (4개 필드 모두 전송) */
    @PatchMapping("/{bookId}")
    public ApiResponse<BookDetailResponse> updateBook(
            @LoginUser Long userId,
            @PathVariable Long bookId,
            @Valid @RequestBody BookUpdateRequest request) {
        return ApiResponse.ok(bookService.updateBook(userId, bookId, request));
    }

    /** 1.5.1 책 삭제 */
    @DeleteMapping("/{bookId}")
    public ApiResponse<Void> deleteBook(@LoginUser Long userId, @PathVariable Long bookId) {
        bookService.deleteBook(userId, bookId);
        return ApiResponse.ok("책이 삭제되었습니다.", null);
    }
}
