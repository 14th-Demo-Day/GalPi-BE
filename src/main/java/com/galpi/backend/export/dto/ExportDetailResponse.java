package com.galpi.backend.export.dto;

import com.galpi.backend.attachment.entity.Attachment;
import com.galpi.backend.export.entity.ExportFormat;
import com.galpi.backend.export.entity.ExportJob;
import com.galpi.backend.export.entity.ExportScope;
import com.galpi.backend.export.entity.ExportStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 1.6.4 내보내기 상태·결과 조회.
 * 설정 값(format, scope, pageIds, include*)은 실패 화면의 '설정으로 돌아가기'에서 화면 복원에 쓴다.
 *
 * @param document    DONE일 때만 값이 있다
 * @param attachments 내보낸 속지들의 첨부 원본 (DONE일 때만 채운다)
 * @param failReason  FAILED일 때만 값이 있다
 */
public record ExportDetailResponse(
        Long exportId,
        Long bookId,
        String bookTitle,
        ExportFormat format,
        ExportScope scope,
        Long basePageId,
        List<Long> pageIds,
        boolean includePhotos,
        boolean includeFileList,
        ExportStatus status,
        DocumentFile document,
        List<ExportAttachmentResponse> attachments,
        String failReason,
        LocalDateTime createdAt) {

    /** 생성된 속지 문서 */
    public record DocumentFile(String fileName, String downloadUrl) {
    }

    /**
     * @param pageIds     내보낸 속지 ID (속지 번호 순)
     * @param attachments 그 속지들의 첨부 (DONE이 아니면 빈 목록을 넘긴다)
     */
    public static ExportDetailResponse of(ExportJob job, List<Long> pageIds, List<Attachment> attachments) {
        DocumentFile document = job.getStatus() == ExportStatus.DONE
                ? new DocumentFile(job.getFileName(), "/api/exports/" + job.getId() + "/download")
                : null;

        return new ExportDetailResponse(
                job.getId(),
                job.getBook().getId(),
                job.getBook().getTitle(),
                job.getFormat(),
                job.getScope(),
                job.getBasePage() == null ? null : job.getBasePage().getId(),
                pageIds,
                job.isIncludePhotos(),
                job.isIncludeFileList(),
                job.getStatus(),
                document,
                attachments.stream().map(ExportAttachmentResponse::from).toList(),
                job.getFailReason(),
                job.getCreatedAt());
    }
}