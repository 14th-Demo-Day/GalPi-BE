package com.galpi.backend.page.entity;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.global.common.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 속지. 클래스명을 {@code Page}로 하지 않는다(Spring Data의 Page와 충돌).
 *
 * <p>createdAt = 처음 기록, updatedAt = 최근 기록. 내용 필드는 유형별로 나뉘고 모두 nullable.
 * "생각의 계기"는 MySQL 예약어 {@code trigger}를 피해 {@code motive}로 둔다.
 */
@Getter
@Entity
@Table(name = "book_page",
        uniqueConstraints = @UniqueConstraint(name = "uk_book_page_book_page_no", columnNames = {"book_id", "page_no"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookPage extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    /** 생성 후 변경 불가 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private PageType pageType;

    /** 책 안에서의 순번 (1부터) */
    @Column(nullable = false)
    private int pageNo;

    // ACTIVITY
    @Column(columnDefinition = "TEXT")
    private String situation;

    @Column(columnDefinition = "TEXT")
    private String task;

    @Column(columnDefinition = "TEXT")
    private String action;

    @Column(columnDefinition = "TEXT")
    private String result;

    // INSIGHT
    @Column(columnDefinition = "TEXT")
    private String motive;

    @Column(columnDefinition = "TEXT")
    private String discovery;

    @Column(columnDefinition = "TEXT")
    private String idea;

    @Column(columnDefinition = "TEXT")
    private String etc;

    // MEMO
    @Column(columnDefinition = "TEXT")
    private String memo;

    private BookPage(Book book, PageType pageType, int pageNo) {
        this.book = book;
        this.pageType = pageType;
        this.pageNo = pageNo;
    }

    /** 내용이 비어 있는 새 속지 */
    public static BookPage createEmpty(Book book, PageType pageType, int pageNo) {
        return new BookPage(book, pageType, pageNo);
    }
}
