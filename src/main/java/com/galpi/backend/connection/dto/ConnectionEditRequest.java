package com.galpi.backend.connection.dto;

import jakarta.validation.constraints.NotNull;

/** 3.3.3 저장한 문장 수정. 길이(1~300자)는 엔티티에서 검사한다 (INVALID_SENTENCE). */
public record ConnectionEditRequest(
        @NotNull(message = "수정할 문장을 입력해주세요.") String finalSentence) {
}
