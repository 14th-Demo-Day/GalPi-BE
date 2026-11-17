package com.galpi.backend.user.controller;

import com.galpi.backend.global.common.ApiResponse;
import com.galpi.backend.global.security.LoginUser;
import com.galpi.backend.user.dto.MyInfoResponse;
import com.galpi.backend.user.dto.PasswordChangeRequest;
import com.galpi.backend.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /** 4.1 내 정보 조회 */
    @GetMapping
    public ApiResponse<MyInfoResponse> getMyInfo(@LoginUser Long userId) {
        return ApiResponse.ok(userService.getMyInfo(userId));
    }

    /** 4.1.2 비밀번호 변경 */
    @PatchMapping("/password")
    public ApiResponse<Void> changePassword(@LoginUser Long userId,
                                            @Valid @RequestBody PasswordChangeRequest request) {
        userService.changePassword(userId, request);
        return ApiResponse.ok("비밀번호가 변경되었습니다.", null);
    }

    /** 4.2.1 기록 초기화 (확인 팝업은 프론트) */
    @DeleteMapping("/records")
    public ApiResponse<Void> resetRecords(@LoginUser Long userId) {
        userService.resetRecords(userId);
        return ApiResponse.ok("기록이 초기화되었습니다.", null);
    }
}
