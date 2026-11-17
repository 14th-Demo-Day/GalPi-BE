package com.galpi.backend.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.galpi.backend.global.error.BusinessException;
import com.galpi.backend.global.error.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordPolicyTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "pass1234!",            // 영문+숫자+특수
            "abcd1",                // 5자 경계, 영문+숫자
            "1234!",                // 숫자+특수
            "abc!@",                // 영문+특수
            "ABCDE12345abcde12345", // 20자 경계, 대소문자 섞임
            "Pass~`[]{}"            // 다양한 특수문자
    })
    void 규칙을_만족하는_비밀번호(String password) {
        assertThat(PasswordPolicy.isValid(password)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "ab1!",                  // 4자
            "ABCDE12345abcde12345a", // 21자
            "abcdefgh",              // 영문만
            "12345678",              // 숫자만
            "!@#$%^&*",              // 특수문자만
            "pass 1234",             // 공백 포함
            "비밀번호1234",            // 한글 포함
            "pass1234\t"             // 탭 포함
    })
    void 규칙을_만족하지_않는_비밀번호(String password) {
        assertThat(PasswordPolicy.isValid(password)).isFalse();
    }

    @Test
    void 규칙_위반이면_INVALID_PASSWORD_FORMAT_예외() {
        assertThatThrownBy(() -> PasswordPolicy.validate("abc"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_PASSWORD_FORMAT);
    }
}
