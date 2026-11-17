package com.galpi.backend.attachment.repository;

import com.galpi.backend.attachment.entity.Attachment;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {

    List<Attachment> findAllByPageIdOrderByIdAsc(Long pageId);

    List<Attachment> findAllByPageIdInOrderByIdAsc(Collection<Long> pageIds);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Attachment a where a.page.id = :pageId")
    int deleteAllByPageId(@Param("pageId") Long pageId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Attachment a where a.page.id in "
            + "(select p.id from BookPage p where p.book.id in :bookIds)")
    int deleteAllByBookIdIn(@Param("bookIds") Collection<Long> bookIds);
}
