package com.galpi.backend.page.dto;

/**
 * 1.3.7 속지 삭제.
 *
 * @param bookDeleted true면 마지막 속지라 책도 삭제됨 → 책장으로, false면 속지 목록으로 이동
 */
public record PageDeleteResponse(Long bookId, boolean bookDeleted) {
}
