package com.galpi.backend.page.dto;

import com.galpi.backend.attachment.dto.AttachmentResponse;
import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.Category;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 1.3.1 속지 조회, 1.3.6 작성 완료 응답.
 *
 * @param category           책의 카테고리 (상단 "ACTIVITY NOTE · 대외활동" 표시용)
 * @param pageCount          책의 전체 속지 수 (1이면 "마지막 속지" 삭제 팝업)
 * @param activityStartDate  책의 시작일
 * @param activityEndDate    책의 종료일 (없으면 null)
 * @param createdAt          처음 기록
 * @param updatedAt          최근 기록
 * @param content            속지 유형별 항목. 값이 없으면 null
 */
public record PageDetailResponse(
        Long pageId,
        Long bookId,
        String bookTitle,
        Category category,
        long pageCount,
        PageType pageType,
        int pageNo,
        LocalDate activityStartDate,
        LocalDate activityEndDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Map<String, String> content,
        List<AttachmentResponse> attachments) {

    public static PageDetailResponse of(BookPage page, long pageCount, List<AttachmentResponse> attachments) {
        Book book = page.getBook();
        return new PageDetailResponse(page.getId(), book.getId(), book.getTitle(), book.getCategory(), pageCount,
                page.getPageType(), page.getPageNo(), book.getStartDate(), book.getEndDate(),
                page.getCreatedAt(), page.getUpdatedAt(), page.getContent(), attachments);
    }
}
