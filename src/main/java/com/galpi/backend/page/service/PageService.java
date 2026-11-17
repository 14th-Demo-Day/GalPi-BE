package com.galpi.backend.page.service;

import com.galpi.backend.attachment.dto.AttachmentResponse;
import com.galpi.backend.attachment.repository.AttachmentRepository;
import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.service.BookDeleter;
import com.galpi.backend.book.service.BookFinder;
import com.galpi.backend.global.file.FileCleaner;
import com.galpi.backend.page.dto.PageCreateResponse;
import com.galpi.backend.page.dto.PageDeleteResponse;
import com.galpi.backend.page.dto.PageDetailResponse;
import com.galpi.backend.page.dto.PageListResponse;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;
import com.galpi.backend.page.repository.BookPageRepository;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PageService {

    private final BookPageRepository bookPageRepository;
    private final AttachmentRepository attachmentRepository;
    private final PageFinder pageFinder;
    private final BookFinder bookFinder;
    private final BookDeleter bookDeleter;
    private final PageNumberPolicy pageNumberPolicy;
    private final FileCleaner fileCleaner;

    /** 1.3.1 속지 조회 */
    public PageDetailResponse getPage(Long userId, Long pageId) {
        BookPage page = pageFinder.getOwnedPage(userId, pageId);
        return toDetail(page);
    }

    /** 1.3.6 작성 완료. 속지 유형은 바꿀 수 없고, 이 유형의 항목만 저장한다. */
    @Transactional
    public PageDetailResponse writePage(Long userId, Long pageId, Map<String, String> content) {
        BookPage page = pageFinder.getOwnedPage(userId, pageId);
        page.writeContent(content);
        bookPageRepository.flush(); // 응답의 updatedAt(최근 기록)이 반영되도록
        return toDetail(page);
    }

    /**
     * 1.3.7 속지 삭제. 첨부도 함께 삭제하고(파일은 DB 커밋 후), 책의 마지막 속지였다면 책도 삭제한다.
     */
    @Transactional
    public PageDeleteResponse deletePage(Long userId, Long pageId) {
        BookPage page = pageFinder.getOwnedPage(userId, pageId);
        Long bookId = page.getBook().getId();

        List<String> fileKeys = attachmentRepository.findFileUrlsByPageId(pageId);
        attachmentRepository.deleteAllByPageId(pageId);
        bookPageRepository.deleteByIdInBulk(pageId);
        fileCleaner.deleteAfterCommit(fileKeys);

        if (bookPageRepository.countByBookId(bookId) == 0) {
            bookDeleter.deleteBooks(List.of(bookId));
            return new PageDeleteResponse(bookId, true);
        }
        pageNumberPolicy.afterPageDeleted(bookId);
        return new PageDeleteResponse(bookId, false);
    }

    /** 1.4.1 속지 목록 (pageNo 오름차순, content 전체) */
    public PageListResponse getPages(Long userId, Long bookId) {
        Book book = bookFinder.getOwnedBook(userId, bookId);
        return PageListResponse.of(book, bookPageRepository.findAllByBookIdOrderByPageNoAsc(bookId));
    }

    /** 1.4.2 속지 추가. 빈 속지를 만든다. */
    @Transactional
    public PageCreateResponse addPage(Long userId, Long bookId, PageType pageType) {
        Book book = bookFinder.getOwnedBook(userId, bookId);
        BookPage page = bookPageRepository.save(
                BookPage.createEmpty(book, pageType, pageNumberPolicy.nextPageNo(bookId)));
        return new PageCreateResponse(page.getId(), page.getPageNo());
    }

    private PageDetailResponse toDetail(BookPage page) {
        long pageCount = bookPageRepository.countByBookId(page.getBook().getId());
        List<AttachmentResponse> attachments = attachmentRepository.findAllByPageIdOrderByIdAsc(page.getId())
                .stream()
                .map(AttachmentResponse::from)
                .toList();
        return PageDetailResponse.of(page, pageCount, attachments);
    }
}
