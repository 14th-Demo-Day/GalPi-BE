package com.galpi.backend.connection.dto;

/**
 * 3.3.1 문장 저장. 길이(1~300자)는 엔티티에서 검사한다 (INVALID_SENTENCE).
 *
 * @param finalSentence 수정한 문장. 보내지 않으면(null) 제안 문장을 그대로 저장
 */
public record ConnectionSaveRequest(String finalSentence) {
}
