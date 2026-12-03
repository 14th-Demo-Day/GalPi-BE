package com.galpi.backend.connection.entity;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * 연결 문장의 근거 1개 = 사용자 원문에서 그대로 발췌한 문장.
 *
 * <p>3.3.2 "원본 기록을 고쳐도 저장한 문장을 덮어쓰지 않음" → 책 이름·속지 유형·번호·발췌문을 스냅샷으로 복사한다.
 * 원본 책·속지가 지워져도 근거는 남도록 FK는 SET NULL (A의 bulk delete에도 DB가 처리).
 */
@Getter
@Entity
@Table(name = "connection_evidence")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConnectionEvidence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "connection_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private ExperienceConnection connection;

    /** 원본 책. 삭제되면 null */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "book_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Book book;

    /** 원본 속지. 삭제되면 null → '원문 보기' 비활성 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "page_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private BookPage page;

    @Column(nullable = false, length = Book.TITLE_MAX_LENGTH)
    private String bookTitleSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PageType pageTypeSnapshot;

    @Column(nullable = false)
    private int pageNoSnapshot;

    /** 발췌한 속지 항목 키 (PageType.fields의 값, 예: "action") */
    @Column(nullable = false, length = 20)
    private String sectionKey;

    /** 사용자 원문에서 그대로 발췌한 문장 */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String quote;

    @Column(nullable = false)
    private int sortOrder;

    private ConnectionEvidence(ExperienceConnection connection, Snapshot snapshot, int sortOrder) {
        this.connection = connection;
        this.book = snapshot.page().getBook();
        this.page = snapshot.page();
        this.bookTitleSnapshot = snapshot.page().getBook().getTitle();
        this.pageTypeSnapshot = snapshot.page().getPageType();
        this.pageNoSnapshot = snapshot.page().getPageNo();
        this.sectionKey = snapshot.sectionKey();
        this.quote = snapshot.quote();
        this.sortOrder = sortOrder;
    }

    static ConnectionEvidence create(ExperienceConnection connection, Snapshot snapshot, int sortOrder) {
        return new ConnectionEvidence(connection, snapshot, sortOrder);
    }

    /** 화면 라벨. 예: "활동 · 01" */
    public String getPageLabel() {
        return pageTypeSnapshot.getLabel() + " · " + "%02d".formatted(pageNoSnapshot);
    }

    /** 근거를 만들 때 넘기는 값. 검증이 끝난 속지·항목·발췌문 */
    public record Snapshot(BookPage page, String sectionKey, String quote) {
    }
}