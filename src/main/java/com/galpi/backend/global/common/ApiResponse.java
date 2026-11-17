package com.galpi.backend.global.common;

import com.galpi.backend.global.error.ErrorCode;

/**
 * 모든 API의 공통 응답 형식.
 *
 * <p>TODO: B와 맞춰야 하는 임시 구현. B의 공통 코드가 develop에 들어오면 교체한다.
 */
public record ApiResponse<T>(boolean success, String code, String message, T data) {

    private static final String OK_CODE = "OK";
    private static final String OK_MESSAGE = "요청이 성공했습니다.";
    private static final String CREATED_CODE = "CREATED";

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, OK_CODE, OK_MESSAGE, data);
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, OK_CODE, message, data);
    }

    public static <T> ApiResponse<T> created(String message, T data) {
        return new ApiResponse<>(true, CREATED_CODE, message, data);
    }

    public static ApiResponse<Void> error(ErrorCode errorCode) {
        return error(errorCode, errorCode.getMessage());
    }

    public static ApiResponse<Void> error(ErrorCode errorCode, String message) {
        return new ApiResponse<>(false, errorCode.name(), message, null);
    }
}
