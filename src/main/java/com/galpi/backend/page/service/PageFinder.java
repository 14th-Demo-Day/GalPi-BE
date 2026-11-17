package com.galpi.backend.page.service;

import com.galpi.backend.global.error.BusinessException;
import com.galpi.backend.global.error.ErrorCode;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.repository.BookPageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 속지 조회 + 소유자 확인. 속지·첨부 서비스가 함께 쓴다.
 */
@Component
@RequiredArgsConstructor
public class PageFinder {

    private final BookPageRepository bookPageRepository;

    /** 없으면 404 PAGE_NOT_FOUND, 다른 사람의 속지면 403 FORBIDDEN. 책을 함께 가져온다. */
    public BookPage getOwnedPage(Long userId, Long pageId) {
        BookPage page = bookPageRepository.findWithBookById(pageId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PAGE_NOT_FOUND));
        if (!page.getBook().isOwnedBy(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return page;
    }
}
