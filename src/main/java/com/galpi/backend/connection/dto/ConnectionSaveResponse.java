package com.galpi.backend.connection.dto;

import com.galpi.backend.connection.entity.ExperienceConnection;

import java.time.LocalDateTime;

/** 3.3.1 문장 저장 결과 */
public record ConnectionSaveResponse(Long connectionId, String finalSentence, LocalDateTime savedAt) {

    public static ConnectionSaveResponse from(ExperienceConnection connection) {
        return new ConnectionSaveResponse(connection.getId(), connection.getFinalSentence(), connection.getSavedAt());
    }
}
