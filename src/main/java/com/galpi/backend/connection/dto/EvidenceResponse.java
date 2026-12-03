package com.galpi.backend.connection.dto;

import com.galpi.backend.connection.entity.ConnectionEvidence;
import com.galpi.backend.page.entity.PageType;

/**
 * 근거 1개. 책 이름·속지 라벨·발췌문은 생성 당시 스냅샷이다.
 *
 * @param bookId     원본 책이 삭제되면 null
 * @param pageId     원본 속지가 삭제되면 null → '원문 보기' 비활성
 * @param pageLabel  예: "활동 · 01"
 * @param sectionKey 발췌한 속지 항목 (예: "action") → '원문 보기'에서 해당 항목 강조
 */
public record EvidenceResponse(
        Long evidenceId,
        Long bookId,
        String bookTitle,
        Long pageId,
        PageType pageType,
        String pageLabel,
        String sectionKey,
        String quote) {

    public static EvidenceResponse from(ConnectionEvidence evidence) {
        return new EvidenceResponse(
                evidence.getId(),
                evidence.getBook() == null ? null : evidence.getBook().getId(),
                evidence.getBookTitleSnapshot(),
                evidence.getPage() == null ? null : evidence.getPage().getId(),
                evidence.getPageTypeSnapshot(),
                evidence.getPageLabel(),
                evidence.getSectionKey(),
                evidence.getQuote());
    }
}
