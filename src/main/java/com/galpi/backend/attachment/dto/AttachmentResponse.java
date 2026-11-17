package com.galpi.backend.attachment.dto;

import com.galpi.backend.attachment.entity.Attachment;

/** 첨부 정보. 1.3.1 속지 조회의 attachments 항목, 1.3.5 업로드 응답에서 쓴다. */
public record AttachmentResponse(Long attachmentId, String originalName, String contentType, Long size) {

    public static AttachmentResponse from(Attachment attachment) {
        return new AttachmentResponse(attachment.getId(), attachment.getOriginalName(),
                attachment.getContentType(), attachment.getSize());
    }
}
