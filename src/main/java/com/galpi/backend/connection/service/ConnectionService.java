package com.galpi.backend.connection.service;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.service.BookFinder;
import com.galpi.backend.connection.ai.AiConnectionOutput;
import com.galpi.backend.connection.ai.AiGenerationException;
import com.galpi.backend.connection.ai.EvidenceValidator;
import com.galpi.backend.connection.ai.EvidenceValidator.ValidatedConnection;
import com.galpi.backend.connection.ai.EvidenceValidator.ValidatedEvidence;
import com.galpi.backend.connection.ai.SentenceGenerator;
import com.galpi.backend.connection.ai.SourceBook;
import com.galpi.backend.connection.dto.ConnectionResponse;
import com.galpi.backend.connection.dto.ConnectionSaveResponse;
import com.galpi.backend.connection.dto.EligibleBooksResponse;
import com.galpi.backend.connection.dto.SavedConnectionListResponse;
import com.galpi.backend.connection.entity.ConnectionEvidence;
import com.galpi.backend.connection.entity.ExperienceConnection;
import com.galpi.backend.connection.repository.ExperienceConnectionRepository;
import com.galpi.backend.global.error.BusinessException;
import com.galpi.backend.global.error.ErrorCode;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.repository.BookPageRepository;
import com.galpi.backend.page.service.PageQueryService;
import com.galpi.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConnectionService {

    private static final int MIN_BOOKS = 2;
    private static final int MAX_BOOKS = 3;
    private static final int MAX_PAGE_SIZE = 50;

    private final ExperienceConnectionRepository connectionRepository;
    private final BookPageRepository bookPageRepository;
    private final UserRepository userRepository;
    private final PageQueryService pageQueryService;
    private final BookFinder bookFinder;
    private final SentenceGenerator sentenceGenerator;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    /** 3.1.1 연결 가능한 책 (유효 기록 기준은 팀원의 ValidRecordPolicy) */
    public EligibleBooksResponse getEligibleBooks(Long userId) {
        return EligibleBooksResponse.of(pageQueryService.findBooksWithValidRecord(userId));
    }

    /**
     * 3.2.1 · 3.2.2 문장 생성.
     * AI 호출은 수 초 걸리므로 DB 트랜잭션 밖에서 한다: ① 원문 읽기(짧은 트랜잭션) → ② Claude 호출·검증 → ③ 저장(짧은 트랜잭션)
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public ConnectionResponse create(Long userId, List<Long> requestedBookIds) {
        List<Long> bookIds = requestedBookIds.stream().distinct().toList();
        if (bookIds.size() < MIN_BOOKS || bookIds.size() > MAX_BOOKS) {
            throw new BusinessException(ErrorCode.INVALID_BOOK_COUNT);
        }

        List<SourceBook> sources = transactionTemplate.execute(status -> loadSources(userId, bookIds));
        ValidatedConnection validated = generateAndValidate(sources);
        return transactionTemplate.execute(status -> saveConnection(userId, validated));
    }

    /** 3.2.3 연결 결과 / 3.3.2 근거 보기 */
    public ConnectionResponse getConnection(Long userId, Long connectionId) {
        return ConnectionResponse.from(getOwnedConnection(userId, connectionId));
    }

    /** 3.3.1 문장 저장 */
    @Transactional
    public ConnectionSaveResponse save(Long userId, Long connectionId, String finalSentence) {
        ExperienceConnection connection = getOwnedConnection(userId, connectionId);
        connection.save(finalSentence, LocalDateTime.now(clock));
        return ConnectionSaveResponse.from(connection);
    }

    /** 3.3.2 저장한 문장 목록 (저장일 최신순) */
    public SavedConnectionListResponse getSaved(Long userId, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE));
        return SavedConnectionListResponse.from(
                connectionRepository.findAllByUserIdAndSavedAtIsNotNullOrderBySavedAtDescIdDesc(userId, pageable));
    }

    /** 3.3.3 저장한 문장 수정 */
    @Transactional
    public ConnectionSaveResponse editSaved(Long userId, Long connectionId, String finalSentence) {
        ExperienceConnection connection = getOwnedConnection(userId, connectionId);
        connection.editFinalSentence(finalSentence);
        return ConnectionSaveResponse.from(connection);
    }

    // ===== 문장 생성 내부 단계 =====

    /** ① 선택한 책이 내 책이고 연결 가능한지 확인하고, 모든 속지의 원문을 모은다 (빈 항목 제외) */
    private List<SourceBook> loadSources(Long userId, List<Long> bookIds) {
        Set<Long> eligibleIds = pageQueryService.findBooksWithValidRecord(userId).stream()
                .map(Book::getId)
                .collect(Collectors.toSet());

        List<SourceBook> sources = new ArrayList<>();
        for (Long bookId : bookIds) {
            Book book = bookFinder.getOwnedBook(userId, bookId); // 없으면 404, 남의 책이면 403
            if (!eligibleIds.contains(bookId)) {
                throw new BusinessException(ErrorCode.BOOK_NOT_ELIGIBLE);
            }
            List<SourceBook.SourcePage> pages = bookPageRepository.findAllByBookIdOrderByPageNoAsc(bookId).stream()
                    .map(ConnectionService::toSourcePage)
                    .filter(page -> !page.content().isEmpty())
                    .toList();
            sources.add(new SourceBook(book.getId(), book.getTitle(), pages));
        }
        return sources;
    }

    /** ② Claude 호출 → 원문 대조 검증. AI 쪽 실패는 모두 502 AI_GENERATION_FAILED */
    private ValidatedConnection generateAndValidate(List<SourceBook> sources) {
        try {
            AiConnectionOutput output = sentenceGenerator.generate(sources);
            return EvidenceValidator.validate(output, sources); // 근거 부족이면 422 INSUFFICIENT_EVIDENCE
        } catch (AiGenerationException e) {
            log.warn("경험 연결 문장 생성 실패: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.AI_GENERATION_FAILED);
        }
    }

    /** ③ 문장과 근거 스냅샷 저장 (아직 savedAt 없음 = 저장 전 결과) */
    private ConnectionResponse saveConnection(Long userId, ValidatedConnection validated) {
        List<Long> pageIds = validated.evidences().stream().map(ValidatedEvidence::pageId).toList();
        Map<Long, BookPage> pages = bookPageRepository.findAllById(pageIds).stream()
                .collect(Collectors.toMap(BookPage::getId, Function.identity()));
        if (pages.size() != pageIds.size()) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_EVIDENCE); // AI를 기다리는 사이 속지가 삭제됨
        }

        ExperienceConnection connection = ExperienceConnection.create(
                userRepository.getReferenceById(userId), validated.sentence());
        for (ValidatedEvidence evidence : validated.evidences()) {
            connection.addEvidence(new ConnectionEvidence.Snapshot(
                    pages.get(evidence.pageId()), evidence.sectionKey(), evidence.quote()));
        }
        return ConnectionResponse.from(connectionRepository.save(connection));
    }

    private static SourceBook.SourcePage toSourcePage(BookPage page) {
        Map<String, String> content = new LinkedHashMap<>();
        page.getContent().forEach((key, value) -> {
            if (value != null && !value.isBlank()) {
                content.put(key, value);
            }
        });
        return new SourceBook.SourcePage(page.getId(), page.getPageType(), page.getPageNo(), content);
    }

    private ExperienceConnection getOwnedConnection(Long userId, Long connectionId) {
        ExperienceConnection connection = connectionRepository.findWithUserById(connectionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONNECTION_NOT_FOUND));
        if (!connection.isOwnedBy(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return connection;
    }
}
