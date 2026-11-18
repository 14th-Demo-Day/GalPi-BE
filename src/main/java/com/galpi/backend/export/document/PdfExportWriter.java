package com.galpi.backend.export.document;

import com.galpi.backend.export.document.ExportContent.ExportPage;
import com.galpi.backend.export.document.ExportContent.Field;
import com.galpi.backend.export.document.ExportContent.Photo;
import com.galpi.backend.export.entity.ExportFormat;
import lombok.RequiredArgsConstructor;
import org.openpdf.text.Chunk;
import org.openpdf.text.Document;
import org.openpdf.text.Font;
import org.openpdf.text.Image;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.pdf.PdfWriter;
import org.openpdf.text.pdf.draw.LineSeparator;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;

@Component
@RequiredArgsConstructor
public class PdfExportWriter implements ExportDocumentWriter {

    private static final float MARGIN = 50f;
    private static final float MAX_IMAGE_HEIGHT = 320f;
    private static final Color TEXT = new Color(0x22, 0x22, 0x22);
    private static final Color GRAY = new Color(0x77, 0x77, 0x77);
    private static final Color GREEN = new Color(0x2F, 0x5D, 0x4A);

    private final ExportFonts fonts;

    @Override
    public ExportFormat format() {
        return ExportFormat.PDF;
    }

    @Override
    public void write(ExportContent content, OutputStream out) {
        Document document = new Document(PageSize.A4, MARGIN, MARGIN, MARGIN, MARGIN);
        try {
            PdfWriter.getInstance(document, out);
            document.open();

            document.add(paragraph(content.bookTitle(), fonts.bold(20, TEXT), 0, 4));
            if (content.period() != null) {
                document.add(paragraph(content.period(), fonts.regular(10, GRAY), 0, 12));
            }

            for (int i = 0; i < content.pages().size(); i++) {
                if (i > 0) {
                    document.newPage();
                }
                writePage(document, content.pages().get(i));
            }
        } catch (IOException e) {
            throw new ExportGenerationException("PDF를 만들 수 없습니다.", e);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    private void writePage(Document document, ExportPage page) throws IOException {
        document.add(paragraph(page.heading(), fonts.bold(14, GREEN), 12, 2));
        if (page.dateLine() != null) {
            document.add(paragraph(page.dateLine(), fonts.regular(9, GRAY), 0, 4));
        }
        document.add(new Chunk(new LineSeparator(0.5f, 100, GRAY, 0, -2)));

        for (Field field : page.fields()) {
            document.add(paragraph(field.label(), fonts.bold(11, TEXT), 14, 4));
            document.add(paragraph(field.text(), fonts.regular(11, TEXT), 0, 0));
        }

        if (!page.photos().isEmpty()) {
            document.add(paragraph("첨부 사진", fonts.bold(11, TEXT), 18, 6));
            float maxWidth = document.getPageSize().getWidth() - MARGIN * 2;
            for (Photo photo : page.photos()) {
                Image image = Image.getInstance(photo.bytes());
                image.scaleToFit(maxWidth, MAX_IMAGE_HEIGHT);
                image.setSpacingAfter(8);
                document.add(image);
            }
        }

        if (!page.fileNames().isEmpty()) {
            document.add(paragraph("첨부 파일", fonts.bold(11, TEXT), 18, 4));
            for (String fileName : page.fileNames()) {
                document.add(paragraph("· " + fileName, fonts.regular(10, TEXT), 0, 2));
            }
        }
    }

    private Paragraph paragraph(String text, Font font, float spacingBefore, float spacingAfter) {
        Paragraph paragraph = new Paragraph(text, font);
        paragraph.setSpacingBefore(spacingBefore);
        paragraph.setSpacingAfter(spacingAfter);
        return paragraph;
    }
}