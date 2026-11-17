package com.galpi.backend.book.entity;

import com.galpi.backend.global.common.BaseTimeEntity;
import com.galpi.backend.global.error.BusinessException;
import com.galpi.backend.global.error.ErrorCode;
import com.galpi.backend.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.concurrent.ThreadLocalRandom;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 책. 하나의 경험(활동)을 담는다.
 */
@Getter
@Entity
@Table(name = "book", indexes = @Index(name = "idx_book_user_start_date", columnList = "user_id, start_date"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Book extends BaseTimeEntity {

    public static final int TITLE_MAX_LENGTH = 12;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** 공백 포함 최대 12자, 중복 허용 */
    @Column(nullable = false, length = TITLE_MAX_LENGTH)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Category category;

    @Column(nullable = false)
    private LocalDate startDate;

    /** 시작일만 선택하면 null */
    private LocalDate endDate;

    /** 만들 때 랜덤으로 정하고 이후에는 바꾸지 않는다 (수정 API에서도 변경 없음) */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 10)
    private CoverColor coverColor;

    private Book(User user, String title, Category category, LocalDate startDate, LocalDate endDate,
                 CoverColor coverColor) {
        validateTitle(title);
        validatePeriod(startDate, endDate);
        this.user = user;
        this.title = title;
        this.category = category;
        this.startDate = startDate;
        this.endDate = endDate;
        this.coverColor = coverColor;
    }

    /** 표지 색은 랜덤으로 정한다. */
    public static Book create(User user, String title, Category category, LocalDate startDate, LocalDate endDate) {
        return create(user, title, category, startDate, endDate, CoverColor.random(ThreadLocalRandom.current()));
    }

    public static Book create(User user, String title, Category category, LocalDate startDate, LocalDate endDate,
                              CoverColor coverColor) {
        return new Book(user, title, category, startDate, endDate, coverColor);
    }

    /** 4개 값을 모두 받아 덮어쓴다. endDate가 null이면 종료일 없음. */
    public void update(String title, Category category, LocalDate startDate, LocalDate endDate) {
        validateTitle(title);
        validatePeriod(startDate, endDate);
        this.title = title;
        this.category = category;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    /** 빈 값(공백만 포함) 또는 공백 포함 12자 초과면 400 INVALID_TITLE_LENGTH */
    private static void validateTitle(String title) {
        if (title == null || title.isBlank() || title.codePointCount(0, title.length()) > TITLE_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_TITLE_LENGTH);
        }
    }

    /** 종료일이 시작일보다 빠르면 400 INVALID_DATE_RANGE (같은 날은 허용) */
    private static void validatePeriod(LocalDate startDate, LocalDate endDate) {
        if (startDate == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "startDate: 필수 값입니다.");
        }
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new BusinessException(ErrorCode.INVALID_DATE_RANGE);
        }
    }

    public boolean isOwnedBy(Long userId) {
        return user.getId().equals(userId);
    }
}
