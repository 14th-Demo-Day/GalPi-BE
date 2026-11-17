package com.galpi.backend.user.service;

import com.galpi.backend.global.error.BusinessException;
import com.galpi.backend.global.error.ErrorCode;

/**
 * 비밀번호 규칙: 5~20자, 영문·숫자·특수문자 중 2종 이상 (대소문자 제한 없음).
 * 회원가입과 비밀번호 변경에서 함께 쓴다.
 *
 * <p>허용 문자는 영문, 숫자, 출력 가능한 ASCII 특수문자(!@#$ 등)뿐이다. 공백·한글 등은 규칙 위반.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 5;
    public static final int MAX_LENGTH = 20;
    private static final int MIN_KINDS = 2;

    private PasswordPolicy() {
    }

    /** 규칙 위반이면 400 INVALID_PASSWORD_FORMAT */
    public static void validate(String password) {
        if (!isValid(password)) {
            throw new BusinessException(ErrorCode.INVALID_PASSWORD_FORMAT);
        }
    }

    public static boolean isValid(String password) {
        if (password == null || password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            return false;
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;
        for (char c : password.toCharArray()) {
            if (isAsciiLetter(c)) {
                hasLetter = true;
            } else if (c >= '0' && c <= '9') {
                hasDigit = true;
            } else if (isAsciiSpecial(c)) {
                hasSpecial = true;
            } else {
                return false;
            }
        }
        int kinds = (hasLetter ? 1 : 0) + (hasDigit ? 1 : 0) + (hasSpecial ? 1 : 0);
        return kinds >= MIN_KINDS;
    }

    private static boolean isAsciiLetter(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    /** 공백을 제외한 출력 가능한 ASCII 중 영문·숫자가 아닌 문자 */
    private static boolean isAsciiSpecial(char c) {
        return c >= '!' && c <= '~' && !Character.isLetterOrDigit(c);
    }
}
