package com.galpi.backend.attachment.service;

import com.galpi.backend.global.error.BusinessException;
import com.galpi.backend.global.error.ErrorCode;
import java.util.Locale;
import java.util.Map;

/**
 * 첨부 규칙: 1개당 최대 10MB, 속지당 최대 10개, 허용 확장자 8종.
 * Content-Type은 클라이언트 값을 믿지 않고 확장자로 정한다.
 */
public final class AttachmentPolicy {

    public static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    public static final int MAX_COUNT_PER_PAGE = 10;
    public static final int MAX_NAME_LENGTH = 255;

    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "png", "image/png",
            "pdf", "application/pdf",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "hwp", "application/x-hwp");

    private AttachmentPolicy() {
    }

    /**
     * 업로드한 파일을 검사하고 저장에 필요한 값을 돌려준다.
     *
     * @param rawName 클라이언트가 보낸 파일명 (경로가 붙어 올 수 있음)
     */
    public static ValidatedFile validate(String rawName, long size) {
        String originalName = stripPath(rawName);
        if (originalName.isBlank() || originalName.length() > MAX_NAME_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "file: 파일 이름이 올바르지 않습니다.");
        }
        if (size <= 0) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "file: 빈 파일은 올릴 수 없습니다.");
        }
        if (size > MAX_FILE_SIZE) {
            throw new BusinessException(ErrorCode.FILE_TOO_LARGE);
        }
        String extension = extensionOf(originalName);
        String contentType = CONTENT_TYPES.get(extension);
        if (contentType == null) {
            throw new BusinessException(ErrorCode.UNSUPPORTED_FILE_TYPE);
        }
        return new ValidatedFile(originalName, extension, contentType);
    }

    public static void checkCount(long currentCount) {
        if (currentCount >= MAX_COUNT_PER_PAGE) {
            throw new BusinessException(ErrorCode.ATTACHMENT_LIMIT_EXCEEDED);
        }
    }

    /** 일부 브라우저는 "C:\\...\\회의록.pdf"처럼 경로를 붙여 보낸다. */
    private static String stripPath(String rawName) {
        if (rawName == null) {
            return "";
        }
        int slash = Math.max(rawName.lastIndexOf('/'), rawName.lastIndexOf('\\'));
        return rawName.substring(slash + 1).strip();
    }

    private static String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    public record ValidatedFile(String originalName, String extension, String contentType) {
    }
}
