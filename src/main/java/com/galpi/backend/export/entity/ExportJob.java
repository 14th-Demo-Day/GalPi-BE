package com.galpi.backend.export.entity;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.global.common.BaseTimeEntity;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.user.entity.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.6 내보내기 작업. 요청 → 비동기 생성 → 다운로드.
 *
 * <p>책·속지는 A 쪽에서 bulk delete로 지우므로 FK에 @OnDelete(CASCADE)를 둔다.
 * (책이 지워지면 작업도 DB가 함께 지운다)
 */
@Getter
@Entity
@Table(name = "export_job")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExportJob extends BaseTimeEntity {

    public static final int FAIL_REASON_MAX_LENGTH = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Book book;

    /** CURRENT일 때 기준 속지. ALL·SELECTED면 null */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "base_page_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private BookPage basePage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ExportFormat format;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ExportScope scope;

    @Column(nullable = false)
    private boolean includePhotos;

    @Column(nullable = false)
    private boolean includeFileList;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExportStatus status;

    /** 다운로드 파일명 (DONE 이후) */
    private String fileName;

    /** FileStorage의 key (DONE 이후) */
    @Column(length = 500)
    private String fileKey;

    @Column(length = FAIL_REASON_MAX_LENGTH)
    private String failReason;

    /** SELECTED일 때 고른 속지 */
    @OneToMany(mappedBy = "exportJob", cascade = CascadeType.PERSIST)
    private List<ExportJobPage> selectedPages = new ArrayList<>();

    private ExportJob(User user, Book book, BookPage basePage, ExportFormat format, ExportScope scope,
                      boolean includePhotos, boolean includeFileList) {
        this.user = user;
        this.book = book;
        this.basePage = basePage;
        this.format = format;
        this.scope = scope;
        this.includePhotos = includePhotos;
        this.includeFileList = includeFileList;
        this.status = ExportStatus.PENDING;
    }

    public static ExportJob create(User user, Book book, BookPage basePage, List<BookPage> selectedPages,
                                   ExportFormat format, ExportScope scope,
                                   boolean includePhotos, boolean includeFileList) {
        ExportJob job = new ExportJob(user, book, basePage, format, scope, includePhotos, includeFileList);
        for (BookPage page : selectedPages) {
            job.selectedPages.add(ExportJobPage.create(job, page));
        }
        return job;
    }

    /** E4 재시도: 같은 설정으로 새 작업 */
    public ExportJob copy() {
        return create(user, book, basePage,
                selectedPages.stream().map(ExportJobPage::getPage).toList(),
                format, scope, includePhotos, includeFileList);
    }

    // ===== 상태 변경 =====

    public void startProcessing() {
        this.status = ExportStatus.PROCESSING;
    }

    public void complete(String fileName, String fileKey) {
        this.status = ExportStatus.DONE;
        this.fileName = fileName;
        this.fileKey = fileKey;
    }

    public void fail(String reason) {
        this.status = ExportStatus.FAILED;
        this.failReason = reason == null ? null
                : reason.substring(0, Math.min(reason.length(), FAIL_REASON_MAX_LENGTH));
    }

    public void cancel() {
        this.status = ExportStatus.CANCELED;
    }

    public boolean isCancelable() {
        return !status.isFinished();
    }

    public boolean isRetryable() {
        return status == ExportStatus.FAILED || status == ExportStatus.CANCELED;
    }

    public boolean isOwnedBy(Long userId) {
        return user.getId().equals(userId);
    }
}