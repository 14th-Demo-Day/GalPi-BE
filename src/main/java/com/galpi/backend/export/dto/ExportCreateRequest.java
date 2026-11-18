package com.galpi.backend.export.dto;

import com.galpi.backend.export.entity.ExportFormat;
import com.galpi.backend.export.entity.ExportScope;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 1.6.1 내보내기 요청.
 * 범위별 필수 값(CURRENT → basePageId, SELECTED → pageIds)은 서비스에서 검사한다 (INVALID_EXPORT_SCOPE).
 *
 * @param basePageId      CURRENT일 때 내보내기를 누른 속지
 * @param pageIds         SELECTED일 때 고른 속지 (순서 무관, 문서에는 속지 번호 순으로 담긴다)
 * @param includePhotos   생략하면 true
 * @param includeFileList 생략하면 true
 */
public record ExportCreateRequest(
        @NotNull(message = "파일 형식을 선택해주세요.") ExportFormat format,
        @NotNull(message = "내보낼 범위를 선택해주세요.") ExportScope scope,
        Long basePageId,
        List<Long> pageIds,
        Boolean includePhotos,
        Boolean includeFileList) {

    public boolean photosIncluded() {
        return includePhotos == null || includePhotos;
    }

    public boolean fileListIncluded() {
        return includeFileList == null || includeFileList;
    }

    public List<Long> selectedPageIds() {
        return pageIds == null ? List.of() : pageIds.stream().distinct().toList();
    }
}