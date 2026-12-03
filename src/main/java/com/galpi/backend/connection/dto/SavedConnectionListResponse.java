package com.galpi.backend.connection.dto;

import com.galpi.backend.connection.entity.ConnectionEvidence;
import com.galpi.backend.connection.entity.ExperienceConnection;
import org.springframework.data.domain.Page;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 3.3.2 저장한 문장 목록 (저장일 최신순). items가 비면 '저장한 문장 없음' 화면.
 *
 * @param totalCount "저장한 문장 2개"
 */
public record SavedConnectionListResponse(
        long totalCount, int page, int size, boolean hasNext, List<Item> items) {

    /**
     * @param bookTitles 카드 아래 책 이름 칩 (생성 당시 이름)
     */
    public record Item(Long connectionId, String finalSentence, LocalDateTime savedAt, List<String> bookTitles) {

        static Item from(ExperienceConnection connection) {
            return new Item(
                    connection.getId(),
                    connection.getFinalSentence(),
                    connection.getSavedAt(),
                    connection.getEvidences().stream().map(ConnectionEvidence::getBookTitleSnapshot).toList());
        }
    }

    public static SavedConnectionListResponse from(Page<ExperienceConnection> page) {
        return new SavedConnectionListResponse(
                page.getTotalElements(),
                page.getNumber(),
                page.getSize(),
                page.hasNext(),
                page.getContent().stream().map(Item::from).toList());
    }
}
