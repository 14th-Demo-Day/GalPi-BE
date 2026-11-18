package com.galpi.backend.export.document;

import com.galpi.backend.export.document.*;
import com.galpi.backend.export.document.ExportContent.ExportPage;
import com.galpi.backend.export.document.ExportContent.Field;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExportDocumentWriterTest {

    private static final Path OUT_DIR = Path.of("build", "export-preview");

    private final ExportContent content = new ExportContent(
            "브랜드 서포터즈",
            "2026.10.01 ~ 2026.12.30",
            List.of(
                    new ExportPage("활동 · 01", "활동 날짜 2026.10.01 ~ 2026.12.30",
                            List.of(new Field(PageFieldLabels.of("situation"), "첫 소개 콘텐츠를 준비했지만\n방향이 정해지지 않았다."),
                                    new Field(PageFieldLabels.of("action"), "기존 게시물 10개를 살펴보고 공통 질문을 정리했다.")),
                            List.of(), List.of("콘텐츠_구성안.pdf")),
                    new ExportPage("인사이트 · 02", "처음 기록 2026.10.01 · 최근 기록 2026.10.03",
                            List.of(new Field(PageFieldLabels.of("discovery"), "기획자도 개발 흐름을 알아야 한다.")),
                            List.of(), List.of())));

    @Test
    void PDF를_만든다() throws Exception {
        Path file = writeWith(new PdfExportWriter(new ExportFonts()), "preview.pdf");
        assertThat(Files.size(file)).isPositive();
    }

    @Test
    void Word를_만든다() throws Exception {
        Path file = writeWith(new DocxExportWriter(), "preview.docx");
        assertThat(Files.size(file)).isPositive();
    }

    private Path writeWith(ExportDocumentWriter writer, String fileName) throws Exception {
        Files.createDirectories(OUT_DIR);
        Path file = OUT_DIR.resolve(fileName);
        try (OutputStream out = Files.newOutputStream(file)) {
            writer.write(content, out);
        }
        return file;
    }
}
