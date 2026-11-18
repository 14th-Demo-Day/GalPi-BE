package com.galpi.backend.export.document;

import java.util.List;

/**
 * 문서 한 개에 들어갈 내용. 작성 안내·빈 항목은 이미 빠진 상태로 받는다 (1.6.3 작성한 내용만).
 *
 * @param period 활동 기간 문구 (예: "2026.10.01 ~ 2026.12.30")
 */
public record ExportContent(String bookTitle, String period, List<ExportPage> pages) {

    /**
     * @param heading   예: "활동 · 01"
     * @param dateLine  예: "활동 날짜 2026.10.01 ~ 2026.12.30" / "처음 기록 2026.10.01 · 최근 기록 2026.10.03"
     * @param photos    includePhotos=false면 빈 목록
     * @param fileNames includeFileList=false면 빈 목록
     */
    public record ExportPage(String heading, String dateLine, List<Field> fields,
                             List<Photo> photos, List<String> fileNames) {
    }

    /** 항목 이름과 사용자가 쓴 내용 */
    public record Field(String label, String text) {
    }

    /** 첨부 사진 원본 */
    public record Photo(String name, String contentType, byte[] bytes) {

        public boolean isPng() {
            return "image/png".equalsIgnoreCase(contentType);
        }
    }
}
