package com.galpi.backend.page.repository;

import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookPageRepository extends JpaRepository<BookPage, Long> {

    /** 소유자 확인을 위해 책을 함께 가져온다. */
    @Query("select p from BookPage p join fetch p.book where p.id = :pageId")
    Optional<BookPage> findWithBookById(@Param("pageId") Long pageId);

    List<BookPage> findAllByBookIdOrderByPageNoAsc(Long bookId);

    long countByBookId(Long bookId);

    @Query("select coalesce(max(p.pageNo), 0) from BookPage p where p.book.id = :bookId")
    int findMaxPageNo(@Param("bookId") Long bookId);

    /** 사용자의 책 중 특정 유형의 속지 (B용 유효 기록 조회) */
    @Query("select p from BookPage p join fetch p.book b where b.user.id = :userId and p.pageType = :pageType")
    List<BookPage> findAllByUserIdAndPageType(@Param("userId") Long userId, @Param("pageType") PageType pageType);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from BookPage p where p.id = :pageId")
    int deleteByIdInBulk(@Param("pageId") Long pageId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from BookPage p where p.book.id in :bookIds")
    int deleteAllByBookIdIn(@Param("bookIds") Collection<Long> bookIds);
}
