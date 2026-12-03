package com.galpi.backend.connection.ai;

/** AI 호출 실패. 서비스에서 502 AI_GENERATION_FAILED로 바꾼다. */
public class AiGenerationException extends RuntimeException {

    public AiGenerationException(String message) {
        super(message);
    }

    public AiGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}
