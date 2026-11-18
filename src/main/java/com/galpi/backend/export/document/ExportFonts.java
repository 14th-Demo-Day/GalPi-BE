package com.galpi.backend.export.document;

import org.openpdf.text.Font;
import org.openpdf.text.pdf.BaseFont;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;

/**
 * PDF 한글 폰트. 서버(Docker)에는 한글 폰트가 없으므로 resources/fonts의 파일을 문서에 포함(embed)한다.
 * 앱 시작 시 한 번 읽고, 파일이 없으면 시작 단계에서 바로 실패한다.
 */
@Component
public class ExportFonts {

    private static final String REGULAR_PATH = "fonts/NotoSansKR-Regular.ttf";
    private static final String BOLD_PATH = "fonts/NotoSansKR-Bold.ttf";

    private final BaseFont regular;
    private final BaseFont bold;

    public ExportFonts() {
        this.regular = load(REGULAR_PATH);
        this.bold = load(BOLD_PATH);
    }

    public Font regular(float size, Color color) {
        return new Font(regular, size, Font.NORMAL, color);
    }

    public Font bold(float size, Color color) {
        return new Font(bold, size, Font.NORMAL, color);
    }

    private static BaseFont load(String path) {
        try (InputStream in = new ClassPathResource(path).getInputStream()) {
            byte[] bytes = in.readAllBytes();
            return BaseFont.createFont(path, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, BaseFont.CACHED, bytes, null);
        } catch (IOException e) {
            throw new IllegalStateException("내보내기용 폰트를 불러올 수 없습니다: " + path, e);
        }
    }
}