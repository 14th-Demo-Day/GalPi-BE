package com.galpi.backend.page.repository;

import com.galpi.backend.page.entity.BookPage;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookPageRepository extends JpaRepository<BookPage, Long> {

    long countByBookId(Long bookId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from BookPage p where p.book.id in :bookIds")
    int deleteAllByBookIdIn(@Param("bookIds") Collection<Long> bookIds);
}
