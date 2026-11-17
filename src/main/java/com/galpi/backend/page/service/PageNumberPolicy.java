package com.galpi.backend.page.service;

import com.galpi.backend.page.repository.BookPageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 속지 번호(pageNo) 규칙을 한곳에 모은다.
 *
 * <p>현재 규칙 (임시 결정):
 * <ul>
 *   <li>새 속지 번호 = 그 책의 가장 큰 번호 + 1</li>
 *   <li>속지를 삭제해도 남은 속지의 번호는 다시 매기지 않는다 (예: 1, 3, 4)</li>
 * </ul>
 * 다시 매기기로 바뀌면 {@link #afterPageDeleted(Long)}만 고치면 된다.
 */
@Component
@RequiredArgsConstructor
public class PageNumberPolicy {

    private final BookPageRepository bookPageRepository;

    public int nextPageNo(Long bookId) {
        return bookPageRepository.findMaxPageNo(bookId) + 1;
    }

    /** 속지 삭제 후 호출된다. 지금은 번호를 그대로 둔다. */
    public void afterPageDeleted(Long bookId) {
        // 번호를 다시 매기지 않음
    }
}
