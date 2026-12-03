package com.galpi.backend.global.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * 에러 코드. 응답의 {@code code}에는 enum 이름이 그대로 내려간다.
 *
 * <p>TODO: B와 맞춰야 하는 임시 구현. B의 공통 코드가 develop에 들어오면 교체한다.
 * 도메인 에러 코드(LOGIN_FAILED, INVALID_TITLE_LENGTH 등)는 해당 기능 단계에서 추가한다.
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 공통
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
    BOOK_NOT_FOUND(HttpStatus.NOT_FOUND, "책을 찾을 수 없습니다."),
    PAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "속지를 찾을 수 없습니다."),
    ATTACHMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "첨부 파일을 찾을 수 없습니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했습니다."),

    // 회원·인증
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호를 확인해주세요."),
    DUPLICATE_LOGIN_ID(HttpStatus.CONFLICT, "이미 사용 중인 아이디입니다."),
    INVALID_PASSWORD_FORMAT(HttpStatus.BAD_REQUEST, "영문, 숫자, 특수문자 중 2가지 이상을 포함한 5~20자여야 합니다."),
    WRONG_CURRENT_PASSWORD(HttpStatus.BAD_REQUEST, "현재 비밀번호가 맞지 않아요. 다시 확인해주세요."),
    PASSWORD_CONFIRM_MISMATCH(HttpStatus.BAD_REQUEST, "새 비밀번호와 일치하지 않아요. 다시 입력해주세요."),

    // 책
    INVALID_TITLE_LENGTH(HttpStatus.BAD_REQUEST, "책 이름은 1~12자로 입력해주세요."),
    INVALID_DATE_RANGE(HttpStatus.BAD_REQUEST, "종료일은 시작일보다 빠를 수 없습니다."),

    // 첨부
    FILE_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE, "파일은 10MB까지 올릴 수 있습니다."),
    UNSUPPORTED_FILE_TYPE(HttpStatus.BAD_REQUEST, "jpg, jpeg, png, pdf, docx, pptx, xlsx, hwp 파일만 올릴 수 있습니다."),
    ATTACHMENT_LIMIT_EXCEEDED(HttpStatus.BAD_REQUEST, "속지 하나에 첨부는 10개까지 올릴 수 있습니다."),

    // 내보내기
    EXPORT_NOT_FOUND(HttpStatus.NOT_FOUND, "내보내기 요청을 찾을 수 없습니다."),
    INVALID_EXPORT_SCOPE(HttpStatus.BAD_REQUEST, "내보낼 속지를 선택해주세요."),
    EXPORT_NOT_CANCELABLE(HttpStatus.CONFLICT, "이미 끝난 내보내기는 취소할 수 없습니다."),
    EXPORT_NOT_RETRYABLE(HttpStatus.CONFLICT, "실패하거나 취소한 내보내기만 다시 시도할 수 있습니다."),
    EXPORT_NOT_READY(HttpStatus.CONFLICT, "파일이 아직 준비되지 않았습니다."),

    // 경험 연결
    CONNECTION_NOT_FOUND(HttpStatus.NOT_FOUND, "연결 결과를 찾을 수 없습니다."),
    INVALID_BOOK_COUNT(HttpStatus.BAD_REQUEST, "서로 다른 책을 2~3권 선택해주세요."),
    BOOK_NOT_ELIGIBLE(HttpStatus.UNPROCESSABLE_CONTENT, "활동 속지의 T·A·R이 각각 20자 이상인 책만 연결할 수 있습니다."),
    INSUFFICIENT_EVIDENCE(HttpStatus.UNPROCESSABLE_CONTENT, "서로 다른 두 경험에서 근거를 찾지 못했습니다."),
    AI_GENERATION_FAILED(HttpStatus.BAD_GATEWAY, "문장을 만들지 못했습니다. 잠시 후 다시 시도해주세요."),
    ALREADY_SAVED(HttpStatus.CONFLICT, "이미 저장한 문장입니다."),
    INVALID_SENTENCE(HttpStatus.BAD_REQUEST, "문장은 1~300자로 입력해주세요."),
    CONNECTION_NOT_SAVED(HttpStatus.CONFLICT, "저장한 문장만 수정할 수 있습니다."),

    // 명세에 없는 프레임워크 상황용 (B와 확인 필요)
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 주소를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다.");

    private final HttpStatus status;
    private final String message;
}
