package com.galpi.backend.book.repository;

import com.galpi.backend.book.entity.Book;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, Long> {

    List<Book> findAllByUserId(Long userId);

    boolean existsByUserId(Long userId);

    /** 로드맵용: 로드맵에 표시되는 분야(ETC 제외)의 책 중 시작일이 to 이전인 책. 종료 쪽 겹침은 서비스에서 거른다. */
    @Query("select b from Book b where b.user.id = :userId "
            + "and b.category <> com.galpi.backend.book.entity.Category.ETC and b.startDate <= :to")
    List<Book> findRoadmapBooksStartingBy(@Param("userId") Long userId, @Param("to") LocalDate to);

    @Query("select b.id from Book b where b.user.id = :userId")
    List<Long> findIdsByUserId(@Param("userId") Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Book b where b.id in :bookIds")
    int deleteAllByIdIn(@Param("bookIds") Collection<Long> bookIds);
}
