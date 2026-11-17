package com.galpi.backend.attachment.controller;

import com.galpi.backend.attachment.dto.AttachmentResponse;
import com.galpi.backend.attachment.service.AttachmentService;
import com.galpi.backend.attachment.service.AttachmentService.DownloadFile;
import com.galpi.backend.global.common.ApiResponse;
import com.galpi.backend.global.security.LoginUser;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class AttachmentController {

    private final AttachmentService attachmentService;

    /** 1.3.5 자료 첨부 (multipart/form-data, 필드명 file) */
    @PostMapping(value = "/api/pages/{pageId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<AttachmentResponse>> upload(
            @LoginUser Long userId,
            @PathVariable Long pageId,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("파일이 첨부되었습니다.", attachmentService.upload(userId, pageId, file)));
    }

    /**
     * 1.3.5 첨부 다운로드. JSON이 아니라 파일 자체를 내려준다.
     * 한글 파일명은 RFC 5987 방식(filename*=UTF-8'')으로 인코딩한다.
     */
    @GetMapping("/api/attachments/{attachmentId}/download")
    public ResponseEntity<Resource> download(@LoginUser Long userId, @PathVariable Long attachmentId) {
        DownloadFile file = attachmentService.download(userId, attachmentId);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(file.originalName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(file.contentType()))
                .contentLength(file.size())
                .body(file.resource());
    }

    /** 1.3.5 첨부 삭제 */
    @DeleteMapping("/api/attachments/{attachmentId}")
    public ApiResponse<Void> delete(@LoginUser Long userId, @PathVariable Long attachmentId) {
        attachmentService.delete(userId, attachmentId);
        return ApiResponse.ok("첨부가 삭제되었습니다.", null);
    }
}
