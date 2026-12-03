package com.galpi.backend.connection.controller;

import com.galpi.backend.connection.dto.ConnectionCreateRequest;
import com.galpi.backend.connection.dto.ConnectionEditRequest;
import com.galpi.backend.connection.dto.ConnectionResponse;
import com.galpi.backend.connection.dto.ConnectionSaveRequest;
import com.galpi.backend.connection.dto.ConnectionSaveResponse;
import com.galpi.backend.connection.dto.EligibleBooksResponse;
import com.galpi.backend.connection.dto.SavedConnectionListResponse;
import com.galpi.backend.connection.service.ConnectionService;
import com.galpi.backend.global.common.ApiResponse;
import com.galpi.backend.global.security.LoginUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/connections")
public class ConnectionController {

    private final ConnectionService connectionService;

    /** 3.1.1 연결 가능한 책 */
    @GetMapping("/eligible-books")
    public ApiResponse<EligibleBooksResponse> getEligibleBooks(@LoginUser Long userId) {
        return ApiResponse.ok(connectionService.getEligibleBooks(userId));
    }

    /** 3.2.1 · 3.2.2 문장 생성 (Claude 호출, 수 초 걸린다) */
    @PostMapping
    public ResponseEntity<ApiResponse<ConnectionResponse>> create(
            @LoginUser Long userId,
            @Valid @RequestBody ConnectionCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("문장을 만들었습니다.",
                        connectionService.create(userId, request.distinctBookIds())));
    }

    /** 3.3.2 저장한 문장 목록 (/{connectionId}보다 먼저 매칭된다) */
    @GetMapping("/saved")
    public ApiResponse<SavedConnectionListResponse> getSaved(
            @LoginUser Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(connectionService.getSaved(userId, page, size));
    }

    /** 3.2.3 연결 결과 조회 / 3.3.2 근거 보기 */
    @GetMapping("/{connectionId}")
    public ApiResponse<ConnectionResponse> getConnection(@LoginUser Long userId, @PathVariable Long connectionId) {
        return ApiResponse.ok(connectionService.getConnection(userId, connectionId));
    }

    /** 3.3.1 문장 저장 */
    @PostMapping("/{connectionId}/save")
    public ApiResponse<ConnectionSaveResponse> save(
            @LoginUser Long userId,
            @PathVariable Long connectionId,
            @RequestBody(required = false) ConnectionSaveRequest request) {
        String sentence = request == null ? null : request.finalSentence();
        return ApiResponse.ok("문장을 저장했습니다.", connectionService.save(userId, connectionId, sentence));
    }

    /** 3.3.3 저장한 문장 수정 */
    @PatchMapping("/{connectionId}")
    public ApiResponse<ConnectionSaveResponse> editSaved(
            @LoginUser Long userId,
            @PathVariable Long connectionId,
            @Valid @RequestBody ConnectionEditRequest request) {
        return ApiResponse.ok("문장을 수정했습니다.",
                connectionService.editSaved(userId, connectionId, request.finalSentence()));
    }
}