package com.galpi.backend.export.service;

import com.galpi.backend.attachment.entity.Attachment;
import com.galpi.backend.attachment.repository.AttachmentRepository;
import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.service.BookFinder;
import com.galpi.backend.export.dto.ExportCreateRequest;
import com.galpi.backend.export.dto.ExportDetailResponse;
import com.galpi.backend.export.dto.ExportJobResponse;
import com.galpi.backend.export.entity.ExportJob;
import com.galpi.backend.export.entity.ExportStatus;
import com.galpi.backend.export.repository.ExportJobRepository;
import com.galpi.backend.global.error.BusinessException;
import com.galpi.backend.global.error.ErrorCode;
import com.galpi.backend.global.file.FileStorage;
import com.galpi.backend.global.file.StoredFileNotFoundException;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.repository.BookPageRepository;
import com.galpi.backend.page.service.PageFinder;
import com.galpi.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExportService {

    private final ExportJobRepository exportJobRepository;
    private final BookPageRepository bookPageRepository;
    private final AttachmentRepository attachmentRepository;
    private final UserRepository userRepository;
    private final BookFinder bookFinder;
    private final PageFinder pageFinder;
    private final ExportPageResolver pageResolver;
    private final FileStorage fileStorage;
    private final ApplicationEventPublisher eventPublisher;

    /** 1.6.1 · 1.6.2 내보내기 요청 */
    @Transactional
    public ExportJobResponse request(Long userId, Long bookId, ExportCreateRequest request) {
        Book book = bookFinder.getOwnedBook(userId, bookId);

        BookPage basePage = null;
        List<BookPage> selectedPages = List.of();
        switch (request.scope()) {
            case CURRENT -> basePage = getPageInBook(userId, request.basePageId(), bookId);
            case SELECTED -> selectedPages = getPagesInBook(request.selectedPageIds(), bookId);
            case ALL -> {
            }
        }

        ExportJob job = exportJobRepository.save(ExportJob.create(
                userRepository.getReferenceById(userId), book, basePage, selectedPages,
                request.format(), request.scope(), request.photosIncluded(), request.fileListIncluded()));
        eventPublisher.publishEvent(new ExportRequestedEvent(job.getId()));
        return ExportJobResponse.from(job);
    }

    /** 1.6.4 상태·결과 조회 */
    public ExportDetailResponse getDetail(Long userId, Long exportId) {
        ExportJob job = getOwnedJob(userId, exportId);
        List<Long> pageIds = pageResolver.resolve(job).stream().map(BookPage::getId).toList();
        List<Attachment> attachments = job.getStatus() == ExportStatus.DONE && !pageIds.isEmpty()
                ? attachmentRepository.findAllByPageIdInOrderByIdAsc(pageIds)
                : List.of();
        return ExportDetailResponse.of(job, pageIds, attachments);
    }

    /** 1.6.4 생성 취소 */
    @Transactional
    public ExportJobResponse cancel(Long userId, Long exportId) {
        ExportJob job = getOwnedJob(userId, exportId);
        if (!job.isCancelable()) {
            throw new BusinessException(ErrorCode.EXPORT_NOT_CANCELABLE);
        }
        job.cancel();
        return ExportJobResponse.from(job);
    }

    /** 1.6.4 다시 시도: 같은 설정으로 새 작업 */
    @Transactional
    public ExportJobResponse retry(Long userId, Long exportId) {
        ExportJob job = getOwnedJob(userId, exportId);
        if (!job.isRetryable()) {
            throw new BusinessException(ErrorCode.EXPORT_NOT_RETRYABLE);
        }
        ExportJob newJob = exportJobRepository.save(job.copy());
        eventPublisher.publishEvent(new ExportRequestedEvent(newJob.getId()));
        return ExportJobResponse.from(newJob);
    }

    /** 1.6.4 속지 문서 다운로드 */
    public DownloadFile download(Long userId, Long exportId) {
        ExportJob job = getOwnedJob(userId, exportId);
        if (job.getStatus() != ExportStatus.DONE) {
            throw new BusinessException(ErrorCode.EXPORT_NOT_READY);
        }
        try {
            Resource resource = fileStorage.load(job.getFileKey());
            return new DownloadFile(resource, job.getFileName(), job.getFormat().getContentType());
        } catch (StoredFileNotFoundException e) {
            log.error("내보내기 기록은 있지만 파일이 없습니다. exportId={}", exportId, e);
            throw new BusinessException(ErrorCode.EXPORT_NOT_FOUND);
        }
    }

    private ExportJob getOwnedJob(Long userId, Long exportId) {
        ExportJob job = exportJobRepository.findWithUserAndBookById(exportId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXPORT_NOT_FOUND));
        if (!job.isOwnedBy(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return job;
    }

    /** CURRENT: 필수 + 이 책의 속지여야 한다 */
    private BookPage getPageInBook(Long userId, Long pageId, Long bookId) {
        if (pageId == null) {
            throw new BusinessException(ErrorCode.INVALID_EXPORT_SCOPE);
        }
        BookPage page = pageFinder.getOwnedPage(userId, pageId);
        if (!page.getBook().getId().equals(bookId)) {
            throw new BusinessException(ErrorCode.PAGE_NOT_FOUND);
        }
        return page;
    }

    /** SELECTED: 1개 이상 + 모두 이 책의 속지여야 한다 */
    private List<BookPage> getPagesInBook(List<Long> pageIds, Long bookId) {
        if (pageIds.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_EXPORT_SCOPE);
        }
        List<BookPage> pages = bookPageRepository.findAllById(pageIds);
        boolean allInBook = pages.size() == pageIds.size()
                && pages.stream().allMatch(page -> page.getBook().getId().equals(bookId));
        if (!allInBook) {
            throw new BusinessException(ErrorCode.PAGE_NOT_FOUND);
        }
        return pages;
    }

    public record DownloadFile(Resource resource, String fileName, String contentType) {
    }
}
