package com.galpi.backend.export.document;

/** 문서 생성 실패. 서비스에서 잡아 작업을 FAILED로 바꾼다. */
public class ExportGenerationException extends RuntimeException {

    public ExportGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}