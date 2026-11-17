package com.galpi.backend.global.error;

import lombok.Getter;

/**
 * 비즈니스 규칙 위반 시 던지는 예외. GlobalExceptionHandler가 공통 응답으로 변환한다.
 *
 * <p>TODO: B와 맞춰야 하는 임시 구현. B의 공통 코드가 develop에 들어오면 교체한다.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
