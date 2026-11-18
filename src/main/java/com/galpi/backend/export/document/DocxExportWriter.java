package com.galpi.backend.export.document;

import com.galpi.backend.export.document.ExportContent.ExportPage;
import com.galpi.backend.export.document.ExportContent.Field;
import com.galpi.backend.export.document.ExportContent.Photo;
import com.galpi.backend.export.entity.ExportFormat;
import org.apache.poi.common.usermodel.PictureType;
import org.apache.poi.openxml4j.exceptions.InvalidFormatException;
import org.apache.poi.util.Units;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Word 문서. PDF와 달리 폰트를 넣지 않고 이름만 지정한다 (열어 보는 PC의 폰트로 표시).
 */
@Component
public class DocxExportWriter implements ExportDocumentWriter {

    private static final String FONT = "맑은 고딕";
    private static final double MAX_IMAGE_WIDTH_PT = 420;
    private static final double MAX_IMAGE_HEIGHT_PT = 280;
    private static final String GRAY = "777777";
    private static final String GREEN = "2F5D4A";

    @Override
    public ExportFormat format() {
        return ExportFormat.DOCX;
    }

    @Override
    public void write(ExportContent content, OutputStream out) {
        try (XWPFDocument document = new XWPFDocument()) {
            addText(document, content.bookTitle(), 20, true, null, false);
            if (content.period() != null) {
                addText(document, content.period(), 10, false, GRAY, false);
            }

            for (int i = 0; i < content.pages().size(); i++) {
                writePage(document, content.pages().get(i), i > 0);
            }

            document.write(out);
        } catch (IOException | InvalidFormatException e) {
            throw new ExportGenerationException("Word 문서를 만들 수 없습니다.", e);
        }
    }

    private void writePage(XWPFDocument document, ExportPage page, boolean newPage)
            throws IOException, InvalidFormatException {
        addText(document, page.heading(), 14, true, GREEN, newPage);
        if (page.dateLine() != null) {
            addText(document, page.dateLine(), 9, false, GRAY, false);
        }

        for (Field field : page.fields()) {
            addText(document, field.label(), 11, true, null, false);
            addText(document, field.text(), 11, false, null, false);
        }

        if (!page.photos().isEmpty()) {
            addText(document, "첨부 사진", 11, true, null, false);
            for (Photo photo : page.photos()) {
                addPicture(document, photo);
            }
        }

        if (!page.fileNames().isEmpty()) {
            addText(document, "첨부 파일", 11, true, null, false);
            for (String fileName : page.fileNames()) {
                addText(document, "· " + fileName, 10, false, null, false);
            }
        }
    }

    /** 줄바꿈(\n)은 run.setText로 표시되지 않아 addBreak()로 나눈다. */
    private void addText(XWPFDocument document, String text, int size, boolean bold, String color,
                         boolean pageBreakBefore) {
        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setPageBreak(pageBreakBefore);
        paragraph.setSpacingAfter(120);

        XWPFRun run = paragraph.createRun();
        run.setFontFamily(FONT);
        run.setFontFamily(FONT, XWPFRun.FontCharRange.eastAsia);
        run.setFontSize(size);
        run.setBold(bold);
        if (color != null) {
            run.setColor(color);
        }

        String[] lines = text.split("\\R", -1);
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                run.addBreak();
            }
            run.setText(lines[i]);
        }
    }

    private void addPicture(XWPFDocument document, Photo photo) throws IOException, InvalidFormatException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(photo.bytes()));
        if (image == null) {
            throw new IOException("이미지를 읽을 수 없습니다: " + photo.name());
        }
        double scale = Math.min(1.0, Math.min(
                MAX_IMAGE_WIDTH_PT / image.getWidth(),
                MAX_IMAGE_HEIGHT_PT / image.getHeight()));

        XWPFRun run = document.createParagraph().createRun();
        run.addPicture(
                new ByteArrayInputStream(photo.bytes()),
                photo.isPng() ? PictureType.PNG : PictureType.JPEG,
                photo.name(),
                Units.toEMU(image.getWidth() * scale),
                Units.toEMU(image.getHeight() * scale));
    }
}