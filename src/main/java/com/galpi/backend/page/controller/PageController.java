package com.galpi.backend.page.controller;

import com.galpi.backend.global.common.ApiResponse;
import com.galpi.backend.global.security.LoginUser;
import com.galpi.backend.page.dto.PageCreateRequest;
import com.galpi.backend.page.dto.PageCreateResponse;
import com.galpi.backend.page.dto.PageDeleteResponse;
import com.galpi.backend.page.dto.PageDetailResponse;
import com.galpi.backend.page.dto.PageListResponse;
import com.galpi.backend.page.dto.PageWriteRequest;
import com.galpi.backend.page.service.PageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PageController {

    private final PageService pageService;

    /** 1.3.1 속지 조회 */
    @GetMapping("/api/pages/{pageId}")
    public ApiResponse<PageDetailResponse> getPage(@LoginUser Long userId, @PathVariable Long pageId) {
        return ApiResponse.ok(pageService.getPage(userId, pageId));
    }

    /** 1.3.6 속지 작성 완료 (1.3.2 활동 / 1.3.3 인사이트 / 1.3.4 자유 메모 공통) */
    @PatchMapping("/api/pages/{pageId}")
    public ApiResponse<PageDetailResponse> writePage(
            @LoginUser Long userId,
            @PathVariable Long pageId,
            @Valid @RequestBody PageWriteRequest request) {
        return ApiResponse.ok(pageService.writePage(userId, pageId, request.content()));
    }

    /** 1.3.7 속지 삭제 */
    @DeleteMapping("/api/pages/{pageId}")
    public ApiResponse<PageDeleteResponse> deletePage(@LoginUser Long userId, @PathVariable Long pageId) {
        PageDeleteResponse response = pageService.deletePage(userId, pageId);
        String message = response.bookDeleted()
                ? "마지막 속지가 삭제되어 책도 함께 삭제되었습니다."
                : "속지가 삭제되었습니다.";
        return ApiResponse.ok(message, response);
    }

    /** 1.4.1 속지 목록 */
    @GetMapping("/api/books/{bookId}/pages")
    public ApiResponse<PageListResponse> getPages(@LoginUser Long userId, @PathVariable Long bookId) {
        return ApiResponse.ok(pageService.getPages(userId, bookId));
    }

    /** 1.4.2 속지 추가 */
    @PostMapping("/api/books/{bookId}/pages")
    public ResponseEntity<ApiResponse<PageCreateResponse>> addPage(
            @LoginUser Long userId,
            @PathVariable Long bookId,
            @Valid @RequestBody PageCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("속지가 생성되었습니다.", pageService.addPage(userId, bookId, request.pageType())));
    }
}
