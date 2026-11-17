package com.galpi.backend.auth.dto;

import com.galpi.backend.user.entity.User;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 비밀번호 확인은 프론트에서만 검증하고 서버로 보내지 않는다.
 * 비밀번호 규칙은 PasswordPolicy가 검사한다 (위반 시 INVALID_PASSWORD_FORMAT).
 */
public record SignupRequest(
        @NotBlank(message = "아이디를 입력해주세요.")
        @Size(max = User.LOGIN_ID_MAX_LENGTH, message = "아이디는 최대 20자입니다.")
        String loginId,
        String password) {
}
