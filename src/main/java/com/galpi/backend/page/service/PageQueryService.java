package com.galpi.backend.page.service;

import com.galpi.backend.attachment.entity.Attachment;
import com.galpi.backend.attachment.repository.AttachmentRepository;
import com.galpi.backend.book.entity.Book;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;
import com.galpi.backend.page.repository.BookPageRepository;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * B(경험 연결·내보내기)가 쓰는 속지 조회 메서드.
 * 소유자 확인은 하지 않으니, 호출하는 쪽에서 userId로 걸러 쓴다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PageQueryService {

    private final BookPageRepository bookPageRepository;
    private final AttachmentRepository attachmentRepository;

    /**
     * 사용자의 책 중 유효 기록(ValidRecordPolicy)을 가진 속지가 1장 이상 있는 책.
     * 순서는 책 시작일 내림차순, 같으면 id 내림차순 (책장 최신순과 같음).
     */
    public List<Book> findBooksWithValidRecord(Long userId) {
        return findValidRecordPages(userId).stream()
                .map(BookPage::getBook)
                .distinct()
                .sorted(Comparator.comparing(Book::getStartDate).reversed()
                        .thenComparing(Book::getId, Comparator.reverseOrder()))
                .toList();
    }

    /** 사용자의 유효 기록 속지 전체 (책별로 근거를 고를 때 사용) */
    public List<BookPage> findValidRecordPages(Long userId) {
        return bookPageRepository.findAllByUserIdAndPageType(userId, PageType.ACTIVITY).stream()
                .filter(ValidRecordPolicy::isValidRecord)
                .toList();
    }

    /** 책의 속지(pageNo 오름차순)와 속지별 첨부 목록 (내보내기용) */
    public List<PageWithAttachments> findPagesWithAttachments(Long bookId) {
        List<BookPage> pages = bookPageRepository.findAllByBookIdOrderByPageNoAsc(bookId);
        if (pages.isEmpty()) {
            return List.of();
        }
        Map<Long, List<Attachment>> attachmentsByPageId = attachmentRepository
                .findAllByPageIdInOrderByIdAsc(pages.stream().map(BookPage::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(a -> a.getPage().getId(), LinkedHashMap::new, Collectors.toList()));
        return pages.stream()
                .map(page -> new PageWithAttachments(page, attachmentsByPageId.getOrDefault(page.getId(), List.of())))
                .toList();
    }

    public record PageWithAttachments(BookPage page, List<Attachment> attachments) {
    }
}
