package com.galpi.backend.attachment.service;

import com.galpi.backend.attachment.dto.AttachmentResponse;
import com.galpi.backend.attachment.entity.Attachment;
import com.galpi.backend.attachment.repository.AttachmentRepository;
import com.galpi.backend.attachment.service.AttachmentPolicy.ValidatedFile;
import com.galpi.backend.global.error.BusinessException;
import com.galpi.backend.global.error.ErrorCode;
import com.galpi.backend.global.file.FileCleaner;
import com.galpi.backend.global.file.FileStorage;
import com.galpi.backend.global.file.StoredFileNotFoundException;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.service.PageFinder;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AttachmentService {

    private final AttachmentRepository attachmentRepository;
    private final PageFinder pageFinder;
    private final FileStorage fileStorage;
    private final FileCleaner fileCleaner;

    /** 1.3.5 자료 첨부. 한 번에 1개. */
    @Transactional
    public AttachmentResponse upload(Long userId, Long pageId, MultipartFile file) {
        BookPage page = pageFinder.getOwnedPage(userId, pageId);
        ValidatedFile validated = AttachmentPolicy.validate(file.getOriginalFilename(), file.getSize());
        AttachmentPolicy.checkCount(attachmentRepository.countByPageId(pageId));

        String key;
        try (InputStream content = file.getInputStream()) {
            key = fileStorage.store(content, validated.extension());
        } catch (IOException e) {
            throw new UncheckedIOException("업로드 파일을 읽을 수 없습니다.", e);
        }
        fileCleaner.deleteOnRollback(key); // DB 저장이 실패하면 파일도 지운다

        Attachment attachment = attachmentRepository.save(Attachment.create(
                page, validated.originalName(), key, validated.contentType(), file.getSize()));
        return AttachmentResponse.from(attachment);
    }

    /** 1.3.5 첨부 다운로드 */
    public DownloadFile download(Long userId, Long attachmentId) {
        Attachment attachment = getOwnedAttachment(userId, attachmentId);
        try {
            Resource resource = fileStorage.load(attachment.getFileUrl());
            return new DownloadFile(resource, attachment.getOriginalName(), attachment.getContentType(),
                    attachment.getSize());
        } catch (StoredFileNotFoundException e) {
            log.error("첨부 기록은 있지만 파일이 없습니다. attachmentId={}", attachmentId, e);
            throw new BusinessException(ErrorCode.ATTACHMENT_NOT_FOUND);
        }
    }

    /** 1.3.5 첨부 삭제. DB 커밋 후 파일을 지운다. */
    @Transactional
    public void delete(Long userId, Long attachmentId) {
        Attachment attachment = getOwnedAttachment(userId, attachmentId);
        attachmentRepository.delete(attachment);
        fileCleaner.deleteAfterCommit(List.of(attachment.getFileUrl()));
    }

    /** 없으면 404 ATTACHMENT_NOT_FOUND, 다른 사람의 첨부면 403 FORBIDDEN */
    private Attachment getOwnedAttachment(Long userId, Long attachmentId) {
        Attachment attachment = attachmentRepository.findWithPageAndBookById(attachmentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ATTACHMENT_NOT_FOUND));
        if (!attachment.getPage().getBook().isOwnedBy(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return attachment;
    }

    public record DownloadFile(Resource resource, String originalName, String contentType, long size) {
    }
}
