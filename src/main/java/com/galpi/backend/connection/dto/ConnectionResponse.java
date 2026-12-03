package com.galpi.backend.connection.dto;

import com.galpi.backend.connection.entity.ExperienceConnection;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 3.2.3 연결 결과 / 3.3.2 근거 보기.
 *
 * @param finalSentence 저장 전이면 null
 * @param savedAt       저장 전이면 null
 * @param bookCount     "2권의 기록에서 찾았어요"
 */
public record ConnectionResponse(
        Long connectionId,
        String suggestedSentence,
        String finalSentence,
        boolean saved,
        LocalDateTime savedAt,
        int bookCount,
        List<EvidenceResponse> evidences,
        LocalDateTime createdAt) {

    public static ConnectionResponse from(ExperienceConnection connection) {
        List<EvidenceResponse> evidences = connection.getEvidences().stream()
                .map(EvidenceResponse::from)
                .toList();
        return new ConnectionResponse(
                connection.getId(),
                connection.getSuggestedSentence(),
                connection.getFinalSentence(),
                connection.isSaved(),
                connection.getSavedAt(),
                evidences.size(), // 근거는 책마다 1개라 근거 수 = 책 권수
                evidences,
                connection.getCreatedAt());
    }
}
