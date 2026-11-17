package com.galpi.backend.attachment.repository;

import com.galpi.backend.attachment.entity.Attachment;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {

    /** 소유자 확인을 위해 속지와 책을 함께 가져온다. */
    @Query("select a from Attachment a join fetch a.page p join fetch p.book where a.id = :attachmentId")
    Optional<Attachment> findWithPageAndBookById(@Param("attachmentId") Long attachmentId);

    List<Attachment> findAllByPageIdOrderByIdAsc(Long pageId);

    List<Attachment> findAllByPageIdInOrderByIdAsc(Collection<Long> pageIds);

    long countByPageId(Long pageId);

    // ===== 파일 정리용 (DB 삭제 전에 저장소 key를 모아 둔다) =====

    @Query("select a.fileUrl from Attachment a where a.page.id = :pageId")
    List<String> findFileUrlsByPageId(@Param("pageId") Long pageId);

    @Query("select a.fileUrl from Attachment a where a.page.book.id in :bookIds")
    List<String> findFileUrlsByBookIdIn(@Param("bookIds") Collection<Long> bookIds);

    // ===== 일괄 삭제 =====

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Attachment a where a.page.id = :pageId")
    int deleteAllByPageId(@Param("pageId") Long pageId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Attachment a where a.page.id in "
            + "(select p.id from BookPage p where p.book.id in :bookIds)")
    int deleteAllByBookIdIn(@Param("bookIds") Collection<Long> bookIds);
}
