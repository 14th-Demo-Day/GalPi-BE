package com.galpi.backend.page.entity;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.global.common.BaseTimeEntity;
import com.galpi.backend.global.error.BusinessException;
import com.galpi.backend.global.error.ErrorCode;
import java.util.LinkedHashMap;
import java.util.Map;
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

    /** 한 항목 최대 길이. MySQL TEXT(65,535바이트)를 넘지 않게 막는다 (한글 3바이트 기준 여유 있게). */
    public static final int CONTENT_MAX_LENGTH = 10_000;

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

    /**
     * 1.3.6 작성 완료. 이 속지 유형의 필드만 받아 내용 전체를 덮어쓴다 (보내지 않은 필드는 null).
     * 빈 문자열·null 허용, 최소 글자 수 없음.
     *
     * @throws BusinessException 다른 유형의 필드가 있거나 한 항목이 너무 길면 400 INVALID_INPUT
     */
    public void writeContent(Map<String, String> content) {
        for (Map.Entry<String, String> entry : content.entrySet()) {
            if (!pageType.hasField(entry.getKey())) {
                throw new BusinessException(ErrorCode.INVALID_INPUT,
                        entry.getKey() + ": " + pageType.name() + " 속지에 없는 항목입니다.");
            }
            String value = entry.getValue();
            if (value != null && value.length() > CONTENT_MAX_LENGTH) {
                throw new BusinessException(ErrorCode.INVALID_INPUT,
                        entry.getKey() + ": 최대 " + CONTENT_MAX_LENGTH + "자까지 입력할 수 있습니다.");
            }
        }
        for (String field : pageType.getFields()) {
            setField(field, content.get(field));
        }
    }

    /** 이 속지 유형의 내용. 키 순서는 화면 순서, 값이 없으면 null. */
    public Map<String, String> getContent() {
        Map<String, String> content = new LinkedHashMap<>();
        for (String field : pageType.getFields()) {
            content.put(field, getField(field));
        }
        return content;
    }

    private String getField(String field) {
        return switch (field) {
            case "situation" -> situation;
            case "task" -> task;
            case "action" -> action;
            case "result" -> result;
            case "motive" -> motive;
            case "discovery" -> discovery;
            case "idea" -> idea;
            case "etc" -> etc;
            case "memo" -> memo;
            default -> throw new IllegalArgumentException("알 수 없는 속지 항목: " + field);
        };
    }

    private void setField(String field, String value) {
        switch (field) {
            case "situation" -> situation = value;
            case "task" -> task = value;
            case "action" -> action = value;
            case "result" -> result = value;
            case "motive" -> motive = value;
            case "discovery" -> discovery = value;
            case "idea" -> idea = value;
            case "etc" -> etc = value;
            case "memo" -> memo = value;
            default -> throw new IllegalArgumentException("알 수 없는 속지 항목: " + field);
        }
    }
}
