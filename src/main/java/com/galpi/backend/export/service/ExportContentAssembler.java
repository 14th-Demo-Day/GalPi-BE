package com.galpi.backend.export.service;

import com.galpi.backend.attachment.entity.Attachment;
import com.galpi.backend.attachment.repository.AttachmentRepository;
import com.galpi.backend.book.entity.Book;
import com.galpi.backend.export.document.ExportContent;
import com.galpi.backend.export.document.ExportContent.ExportPage;
import com.galpi.backend.export.document.ExportContent.Field;
import com.galpi.backend.export.document.ExportContent.Photo;
import com.galpi.backend.export.document.ExportGenerationException;
import com.galpi.backend.export.document.PageFieldLabels;
import com.galpi.backend.export.entity.ExportJob;
import com.galpi.backend.global.file.FileStorage;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * DB 데이터를 문서용 ExportContent로 바꾼다. 트랜잭션 안에서 호출한다.
 * 1.6.3 작성한 내용만 담는다: 빈 항목은 빼고, 첨부 사진·파일 목록은 옵션에 따라 담는다.
 */
@Component
@RequiredArgsConstructor
public class ExportContentAssembler {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private final AttachmentRepository attachmentRepository;
    private final FileStorage fileStorage;

    public ExportContent assemble(ExportJob job, List<BookPage> pages) {
        Book book = job.getBook();
        String period = period(book);

        List<Long> pageIds = pages.stream().map(BookPage::getId).toList();
        Map<Long, List<Attachment>> attachmentsByPage = attachmentRepository.findAllByPageIdInOrderByIdAsc(pageIds)
                .stream()
                .collect(Collectors.groupingBy(attachment -> attachment.getPage().getId()));

        List<ExportPage> exportPages = pages.stream()
                .map(page -> toExportPage(job, page, period,
                        attachmentsByPage.getOrDefault(page.getId(), List.of())))
                .toList();

        return new ExportContent(book.getTitle(), period, exportPages);
    }

    private ExportPage toExportPage(ExportJob job, BookPage page, String period, List<Attachment> attachments) {
        String heading = page.getPageType().getLabel() + " · " + "%02d".formatted(page.getPageNo());
        String dateLine = page.getPageType() == PageType.ACTIVITY
                ? "활동 날짜 " + period
                : "처음 기록 " + format(page.getCreatedAt()) + " · 최근 기록 " + format(page.getUpdatedAt());

        List<Field> fields = page.getContent().entrySet().stream()
                .filter(entry -> entry.getValue() != null && !entry.getValue().isBlank())
                .map(entry -> new Field(PageFieldLabels.of(entry.getKey()), entry.getValue().strip()))
                .toList();

        List<Photo> photos = job.isIncludePhotos()
                ? attachments.stream().filter(this::isImage).map(this::loadPhoto).toList()
                : List.of();

        List<String> fileNames = job.isIncludeFileList()
                ? attachments.stream().filter(attachment -> !isImage(attachment))
                  .map(Attachment::getOriginalName).toList()
                : List.of();

        return new ExportPage(heading, dateLine, fields, photos, fileNames);
    }

    private boolean isImage(Attachment attachment) {
        return attachment.getContentType().startsWith("image/");
    }

    private Photo loadPhoto(Attachment attachment) {
        try (InputStream in = fileStorage.load(attachment.getFileUrl()).getInputStream()) {
            return new Photo(attachment.getOriginalName(), attachment.getContentType(), in.readAllBytes());
        } catch (IOException | RuntimeException e) {
            throw new ExportGenerationException("첨부 사진을 불러올 수 없습니다: " + attachment.getOriginalName(), e);
        }
    }

    /** 시작일만 있으면 "2026.10.01 ~" */
    private String period(Book book) {
        String start = format(book.getStartDate());
        return book.getEndDate() == null ? start + " ~" : start + " ~ " + format(book.getEndDate());
    }

    private String format(TemporalAccessor date) {
        return DATE.format(date);
    }
}