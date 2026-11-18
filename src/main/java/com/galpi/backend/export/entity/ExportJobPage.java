package com.galpi.backend.export.entity;

import com.galpi.backend.page.entity.BookPage;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * SELECTED 범위에서 고른 속지. 속지가 지워지면 이 행만 DB가 지운다.
 */
@Getter
@Entity
@Table(name = "export_job_page")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExportJobPage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "export_job_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private ExportJob exportJob;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "page_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private BookPage page;

    private ExportJobPage(ExportJob exportJob, BookPage page) {
        this.exportJob = exportJob;
        this.page = page;
    }

    static ExportJobPage create(ExportJob exportJob, BookPage page) {
        return new ExportJobPage(exportJob, page);
    }
}