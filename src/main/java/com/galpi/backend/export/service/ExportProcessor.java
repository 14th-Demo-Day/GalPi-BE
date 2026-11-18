package com.galpi.backend.export.service;

import com.galpi.backend.export.config.ExportAsyncConfig;
import com.galpi.backend.export.document.ExportContent;
import com.galpi.backend.export.document.ExportDocumentWriter;
import com.galpi.backend.export.document.ExportGenerationException;
import com.galpi.backend.export.entity.ExportFormat;
import com.galpi.backend.export.entity.ExportJob;
import com.galpi.backend.export.entity.ExportStatus;
import com.galpi.backend.export.repository.ExportJobRepository;
import com.galpi.backend.global.file.FileStorage;
import com.galpi.backend.page.entity.BookPage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;

/**
 * 내보내기 문서를 별도 스레드에서 만든다.
 *
 * <p>트랜잭션을 짧게 세 번으로 나눈다: ① PROCESSING + 데이터 읽기 → (트랜잭션 밖) 문서 작성·파일 저장
 * → ② DONE. 실패하면 ③ FAILED. 작성 중 취소되면 만든 파일을 지운다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExportProcessor {

    private static final String UNKNOWN_FAILURE = "파일을 만드는 중 오류가 발생했습니다.";

    private final ExportJobRepository exportJobRepository;
    private final ExportPageResolver pageResolver;
    private final ExportContentAssembler assembler;
    private final List<ExportDocumentWriter> writers;
    private final FileStorage fileStorage;
    private final TransactionTemplate transactionTemplate;

    @Async(ExportAsyncConfig.EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(ExportRequestedEvent event) {
        process(event.exportJobId());
    }

    /** 테스트에서 동기로 부를 수 있게 public */
    public void process(Long jobId) {
        try {
            Prepared prepared = transactionTemplate.execute(status -> prepare(jobId));
            if (prepared == null) {
                return; // 없거나, 이미 취소됐거나, 내보낼 속지가 없어 FAILED 처리됨
            }

            byte[] bytes = render(prepared.format(), prepared.content());
            String key = fileStorage.store(new ByteArrayInputStream(bytes), prepared.format().getExtension());

            Boolean saved = transactionTemplate.execute(status -> complete(jobId, prepared.fileName(), key));
            if (!Boolean.TRUE.equals(saved)) {
                fileStorage.delete(key); // 작성 중에 취소·삭제됨
            }
        } catch (RuntimeException e) {
            log.error("내보내기 생성 실패. exportJobId={}", jobId, e);
            transactionTemplate.executeWithoutResult(status -> fail(jobId, e));
        }
    }

    private Prepared prepare(Long jobId) {
        ExportJob job = exportJobRepository.findById(jobId).orElse(null);
        if (job == null || job.getStatus() != ExportStatus.PENDING) {
            return null;
        }
        job.startProcessing();

        List<BookPage> pages = pageResolver.resolve(job);
        if (pages.isEmpty()) {
            job.fail("내보낼 속지가 없습니다.");
            return null;
        }
        ExportContent content = assembler.assemble(job, pages);
        return new Prepared(job.getFormat(), fileName(job, pages), content);
    }

    private byte[] render(ExportFormat format, ExportContent content) {
        ExportDocumentWriter writer = writers.stream()
                .filter(candidate -> candidate.format() == format)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("작성기가 없습니다: " + format));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writer.write(content, out);
        return out.toByteArray();
    }

    private boolean complete(Long jobId, String fileName, String key) {
        ExportJob job = exportJobRepository.findById(jobId).orElse(null);
        if (job == null || job.getStatus() == ExportStatus.CANCELED) {
            return false;
        }
        job.complete(fileName, key);
        return true;
    }

    private void fail(Long jobId, RuntimeException e) {
        exportJobRepository.findById(jobId)
                .filter(job -> !job.getStatus().isFinished())
                .ifPresent(job -> job.fail(e instanceof ExportGenerationException ? e.getMessage() : UNKNOWN_FAILURE));
    }

    /** 예: 브랜드_서포터즈_활동.pdf / 브랜드_서포터즈_전체.docx / 브랜드_서포터즈_선택_2장.pdf */
    private String fileName(ExportJob job, List<BookPage> pages) {
        String suffix = switch (job.getScope()) {
            case CURRENT -> pages.getFirst().getPageType().getLabel();
            case ALL -> "전체";
            case SELECTED -> "선택_" + pages.size() + "장";
        };
        String base = (job.getBook().getTitle() + "_" + suffix)
                .replaceAll("[\\\\/:*?\"<>|]", "")
                .replaceAll("\\s+", "_");
        return base + "." + job.getFormat().getExtension();
    }

    private record Prepared(ExportFormat format, String fileName, ExportContent content) {
    }
}