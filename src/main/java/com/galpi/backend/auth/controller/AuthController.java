package com.galpi.backend.auth.controller;

import com.galpi.backend.auth.dto.LoginRequest;
import com.galpi.backend.auth.dto.LoginResponse;
import com.galpi.backend.auth.dto.SignupRequest;
import com.galpi.backend.auth.dto.SignupResponse;
import com.galpi.backend.auth.service.AuthService;
import com.galpi.backend.global.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** 0.1.3 회원가입 */
    @PostMapping("/signup")
    public ResponseEntity<ApiResponse<SignupResponse>> signup(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("회원가입이 완료되었습니다.", authService.signup(request)));
    }

    /** 0.1.1 로그인 */
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    /**
     * 4.3.1 로그아웃. 서버는 토큰 상태를 저장하지 않으므로 200만 응답한다 (토큰 삭제는 프론트).
     * 유효한 토큰이 있어야 호출할 수 있다.
     */
    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        return ApiResponse.ok("로그아웃되었습니다.", null);
    }
}
