package com.galpi.backend.user.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 4.1.2 비밀번호 변경. 새 비밀번호 규칙은 PasswordPolicy가 검사한다 (INVALID_PASSWORD_FORMAT).
 */
public record PasswordChangeRequest(
        @NotBlank(message = "현재 비밀번호를 입력해주세요.") String currentPassword,
        String newPassword,
        String newPasswordConfirm) {
}
