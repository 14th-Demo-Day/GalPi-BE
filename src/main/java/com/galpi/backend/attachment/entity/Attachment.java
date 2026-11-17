package com.galpi.backend.attachment.entity;

import com.galpi.backend.page.entity.BookPage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * 속지 첨부 파일. 수정이 없어서 BaseTimeEntity 대신 createdAt만 둔다.
 */
@Getter
@Entity
@Table(name = "attachment")
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Attachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "page_id", nullable = false)
    private BookPage page;

    /** 업로드한 원래 파일명 */
    @Column(nullable = false)
    private String originalName;

    /** 저장 위치. 로컬 단계에서는 저장 경로, S3 전환 후에는 B와 정한 값(URL 또는 key) */
    @Column(nullable = false, length = 500)
    private String fileUrl;

    @Column(nullable = false, length = 100)
    private String contentType;

    /** 바이트 */
    @Column(nullable = false)
    private Long size;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private Attachment(BookPage page, String originalName, String fileUrl, String contentType, Long size) {
        this.page = page;
        this.originalName = originalName;
        this.fileUrl = fileUrl;
        this.contentType = contentType;
        this.size = size;
    }

    public static Attachment create(BookPage page, String originalName, String fileUrl, String contentType, Long size) {
        return new Attachment(page, originalName, fileUrl, contentType, size);
    }
}
