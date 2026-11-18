package com.galpi.backend.export.document;

import com.galpi.backend.export.entity.ExportFormat;

import java.io.OutputStream;

/** 형식별 문서 작성기. 서비스는 format()으로 작성기를 고른다. */
public interface ExportDocumentWriter {

    ExportFormat format();

    /** @throws ExportGenerationException 문서를 만들 수 없을 때 (깨진 이미지 등) */
    void write(ExportContent content, OutputStream out);
}