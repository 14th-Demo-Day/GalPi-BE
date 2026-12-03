package com.galpi.backend.connection.ai;

import com.galpi.backend.page.entity.PageType;

import java.util.List;
import java.util.Map;

/**
 * AI에 보낼 책 한 권의 원문. 서비스가 DB에서 읽어 만든다 (AI 쪽은 DB를 모른다).
 */
public record SourceBook(Long bookId, String title, List<SourcePage> pages) {

    /**
     * @param content 속지 항목 키 → 원문 (BookPage.getContent()와 같은 형태, 빈 값 제외)
     */
    public record SourcePage(Long pageId, PageType pageType, int pageNo, Map<String, String> content) {
    }
}
