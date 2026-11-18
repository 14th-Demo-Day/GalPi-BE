package com.galpi.backend.export.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor

        @Getter
        @RequiredArgsConstructor
public enum ExportFormat {
    PDF("pdf", "application/pdf"),
            DOCX("docx", "application/vnd.openxmlformats-" +
                    "officedocument.wordprocessingml.document");

    /** 저장할 확장자 (점 없이) */
            private final String extension;
            /** 다운로드 응답의 Content-Type */
            private final String contentType;
        }
