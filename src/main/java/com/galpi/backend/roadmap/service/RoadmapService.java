package com.galpi.backend.roadmap.service;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.Category;
import com.galpi.backend.book.repository.BookRepository;
import com.galpi.backend.book.service.BookFinder;
import com.galpi.backend.page.repository.BookPageRepository;
import com.galpi.backend.roadmap.dto.QuarterBookResponse;
import com.galpi.backend.roadmap.dto.RoadmapBookResponse;
import com.galpi.backend.roadmap.dto.RoadmapResponse;
import com.galpi.backend.roadmap.dto.RoadmapYearsResponse;
import com.galpi.backend.roadmap.dto.RoadmapYearsResponse.YearItem;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 로드맵 조회 전용. 모든 목록에서 ETC 책은 제외한다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoadmapService {

    private static final int YEAR_RANGE = 5;
    private static final List<Category> ROADMAP_CATEGORIES = Arrays.stream(Category.values())
            .filter(Category::isShownOnRoadmap)
            .toList();

    private final BookRepository bookRepository;
    private final BookPageRepository bookPageRepository;
    private final BookFinder bookFinder;
    private final Clock clock;

    /** 2.1 연간 로드맵 */
    public RoadmapResponse getYearlyRoadmap(Long userId, int year) {
        List<Book> books = findOverlapping(userId, RoadmapPeriod.yearStart(year), RoadmapPeriod.yearEnd(year));
        Map<Category, List<Book>> byCategory = books.stream().collect(Collectors.groupingBy(Book::getCategory));

        List<RoadmapResponse.Row> rows = ROADMAP_CATEGORIES.stream()
                .map(category -> RoadmapResponse.Row.of(category,
                        LaneAssigner.assign(byCategory.getOrDefault(category, List.of()))))
                .toList();
        return new RoadmapResponse(year, rows);
    }

    /** 2.1.3 책 상세 패널 */
    public RoadmapBookResponse getBookPanel(Long userId, Long bookId) {
        Book book = bookFinder.getOwnedBook(userId, bookId);
        return RoadmapBookResponse.of(book, RoadmapPeriod.statusOf(book, LocalDate.now(clock)),
                bookPageRepository.countByBookId(bookId));
    }

    /** 2.2.1 연도 목록: 올해 기준 과거 5년 ~ 미래 5년 */
    public RoadmapYearsResponse getYears(Long userId) {
        int currentYear = LocalDate.now(clock).getYear();
        int firstYear = currentYear - YEAR_RANGE;
        int lastYear = currentYear + YEAR_RANGE;
        List<Book> books = findOverlapping(userId, RoadmapPeriod.yearStart(firstYear), RoadmapPeriod.yearEnd(lastYear));

        List<YearItem> years = IntStream.rangeClosed(firstYear, lastYear)
                .mapToObj(year -> new YearItem(year, books.stream().anyMatch(book ->
                        RoadmapPeriod.overlaps(book, RoadmapPeriod.yearStart(year), RoadmapPeriod.yearEnd(year)))))
                .toList();
        return new RoadmapYearsResponse(currentYear, years);
    }

    /**
     * 2.2.2 분기별 조회·검색. 분기와 기간이 겹치는 책 전체 (페이징 없음, "더 보기"는 프론트).
     * 정렬은 시작일 오름차순, 같으면 bookId 오름차순.
     *
     * @param keyword 책 이름 부분 일치 (대소문자 무시). 비어 있으면 전체
     */
    public List<QuarterBookResponse> getQuarterBooks(Long userId, int year, int quarter, String keyword) {
        String normalized = keyword == null ? "" : keyword.strip().toLowerCase(Locale.ROOT);
        return findOverlapping(userId, RoadmapPeriod.quarterStart(year, quarter), RoadmapPeriod.quarterEnd(year, quarter))
                .stream()
                .filter(book -> normalized.isEmpty() || book.getTitle().toLowerCase(Locale.ROOT).contains(normalized))
                .sorted(Comparator.comparing(Book::getStartDate).thenComparing(Book::getId))
                .map(QuarterBookResponse::from)
                .toList();
    }

    /** [from, to]와 기간이 겹치는 ETC 외 책 */
    private List<Book> findOverlapping(Long userId, LocalDate from, LocalDate to) {
        return bookRepository.findRoadmapBooksStartingBy(userId, to).stream()
                .filter(book -> RoadmapPeriod.overlaps(book, from, to))
                .toList();
    }
}
