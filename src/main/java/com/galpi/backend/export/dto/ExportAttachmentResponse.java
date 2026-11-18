package com.galpi.backend.export.dto;

import com.galpi.backend.attachment.entity.Attachment;

/** 1.6.3 첨부 원본은 문서와 합치지 않고 따로 다운로드한다 (기존 첨부 다운로드 API 사용). */
public record ExportAttachmentResponse(
        Long attachmentId, String originalName, String contentType, Long size, String downloadUrl) {

    public static ExportAttachmentResponse from(Attachment attachment) {
        return new ExportAttachmentResponse(
                attachment.getId(),
                attachment.getOriginalName(),
                attachment.getContentType(),
                attachment.getSize(),
                "/api/attachments/" + attachment.getId() + "/download");
    }
}