package com.galpi.backend.book.service;

import com.galpi.backend.attachment.repository.AttachmentRepository;
import com.galpi.backend.book.repository.BookRepository;
import com.galpi.backend.page.repository.BookPageRepository;
import java.util.Collection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 책과 그 안의 속지·첨부를 함께 삭제한다. 책 삭제, 마지막 속지 삭제, 기록 초기화에서 쓴다.
 *
 * <p>FK 순서대로 첨부 → 속지 → 책을 지운다. B 테이블(export, evidence)은 B 엔티티의 @OnDelete(DB 제약)가
 * 처리하므로 여기서 건드리지 않는다.
 *
 * <p>TODO(6단계): 첨부 파일(디스크·S3) 삭제를 트랜잭션 커밋 후에 실행하도록 연결
 */
@Component
@RequiredArgsConstructor
public class BookDeleter {

    private final BookRepository bookRepository;
    private final BookPageRepository bookPageRepository;
    private final AttachmentRepository attachmentRepository;

    /** 호출하는 쪽 트랜잭션 안에서만 실행한다. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void deleteBooks(Collection<Long> bookIds) {
        if (bookIds.isEmpty()) {
            return;
        }
        attachmentRepository.deleteAllByBookIdIn(bookIds);
        bookPageRepository.deleteAllByBookIdIn(bookIds);
        bookRepository.deleteAllByIdIn(bookIds);
    }
}
