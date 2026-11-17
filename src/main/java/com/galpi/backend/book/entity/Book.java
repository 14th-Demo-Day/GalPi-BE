package com.galpi.backend.book.entity;

import com.galpi.backend.global.common.BaseTimeEntity;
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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 책. 하나의 경험(활동)을 담는다. 표지 색은 저장하지 않는다(프론트에서 bookId로 결정).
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

    private Book(User user, String title, Category category, LocalDate startDate, LocalDate endDate) {
        this.user = user;
        this.title = title;
        this.category = category;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public static Book create(User user, String title, Category category, LocalDate startDate, LocalDate endDate) {
        return new Book(user, title, category, startDate, endDate);
    }

    public void update(String title, Category category, LocalDate startDate, LocalDate endDate) {
        this.title = title;
        this.category = category;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public boolean isOwnedBy(Long userId) {
        return user.getId().equals(userId);
    }
}
