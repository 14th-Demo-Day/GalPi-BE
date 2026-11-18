package com.galpi.backend.export.controller;

import com.galpi.backend.export.dto.ExportCreateRequest;
import com.galpi.backend.export.dto.ExportDetailResponse;
import com.galpi.backend.export.dto.ExportJobResponse;
import com.galpi.backend.export.service.ExportService;
import com.galpi.backend.export.service.ExportService.DownloadFile;
import com.galpi.backend.global.common.ApiResponse;
import com.galpi.backend.global.security.LoginUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequiredArgsConstructor
public class ExportController {

    private final ExportService exportService;

    /** E1. 1.6.1 · 1.6.2 내보내기 요청. 생성은 비동기라 202를 준다. */
    @PostMapping("/api/books/{bookId}/exports")
    public ResponseEntity<ApiResponse<ExportJobResponse>> request(
            @LoginUser Long userId,
            @PathVariable Long bookId,
            @Valid @RequestBody ExportCreateRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.ok("내보내기를 시작했습니다.", exportService.request(userId, bookId, request)));
    }

    /** E2. 1.6.4 상태·결과 조회 (프론트는 DONE/FAILED가 될 때까지 1~2초 간격으로 조회) */
    @GetMapping("/api/exports/{exportId}")
    public ApiResponse<ExportDetailResponse> getDetail(@LoginUser Long userId, @PathVariable Long exportId) {
        return ApiResponse.ok(exportService.getDetail(userId, exportId));
    }

    /** E3. 1.6.4 생성 취소 */
    @PostMapping("/api/exports/{exportId}/cancel")
    public ApiResponse<ExportJobResponse> cancel(@LoginUser Long userId, @PathVariable Long exportId) {
        return ApiResponse.ok("내보내기를 취소했습니다.", exportService.cancel(userId, exportId));
    }

    /** E4. 1.6.4 다시 시도. 같은 설정으로 새 작업을 만든다. */
    @PostMapping("/api/exports/{exportId}/retry")
    public ResponseEntity<ApiResponse<ExportJobResponse>> retry(@LoginUser Long userId, @PathVariable Long exportId) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.ok("내보내기를 다시 시작했습니다.", exportService.retry(userId, exportId)));
    }

    /**
     * E5. 1.6.4 속지 문서 다운로드. JSON이 아니라 파일 자체를 내려준다.
     * 첨부 원본은 기존 /api/attachments/{id}/download를 쓴다.
     */
    @GetMapping("/api/exports/{exportId}/download")
    public ResponseEntity<Resource> download(@LoginUser Long userId, @PathVariable Long exportId) {
        DownloadFile file = exportService.download(userId, exportId);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(file.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(file.contentType()))
                .body(file.resource());
    }
}