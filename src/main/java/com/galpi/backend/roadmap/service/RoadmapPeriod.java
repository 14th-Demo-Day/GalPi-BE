package com.galpi.backend.roadmap.service;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.BookStatus;
import java.time.LocalDate;
import java.time.temporal.IsoFields;

/**
 * 로드맵 날짜 규칙.
 * <ul>
 *   <li>실효 종료일: 종료일이 없으면 시작일이 속한 분기의 마지막 날 (예: 2026-10-01 → 2026-12-31)</li>
 *   <li>겹침: 책 기간 [시작일, 실효 종료일]과 조회 범위 [from, to]가 하루라도 겹치면 포함</li>
 * </ul>
 */
public final class RoadmapPeriod {

    private RoadmapPeriod() {
    }

    public static LocalDate effectiveEndDate(Book book) {
        return effectiveEndDate(book.getStartDate(), book.getEndDate());
    }

    public static LocalDate effectiveEndDate(LocalDate startDate, LocalDate endDate) {
        return endDate != null ? endDate : lastDayOfQuarter(startDate);
    }

    public static LocalDate lastDayOfQuarter(LocalDate date) {
        int quarter = date.get(IsoFields.QUARTER_OF_YEAR);
        return quarterStart(date.getYear(), quarter).plusMonths(3).minusDays(1);
    }

    /** @param quarter 1~4 */
    public static LocalDate quarterStart(int year, int quarter) {
        return LocalDate.of(year, (quarter - 1) * 3 + 1, 1);
    }

    public static LocalDate quarterEnd(int year, int quarter) {
        return quarterStart(year, quarter).plusMonths(3).minusDays(1);
    }

    public static LocalDate yearStart(int year) {
        return LocalDate.of(year, 1, 1);
    }

    public static LocalDate yearEnd(int year) {
        return LocalDate.of(year, 12, 31);
    }

    /** 책 기간이 [from, to]와 겹치는지 (양 끝 포함) */
    public static boolean overlaps(Book book, LocalDate from, LocalDate to) {
        return !book.getStartDate().isAfter(to) && !effectiveEndDate(book).isBefore(from);
    }

    /** 실효 종료일이 오늘보다 이전이면 COMPLETED, 아니면(오늘 포함) IN_PROGRESS */
    public static BookStatus statusOf(Book book, LocalDate today) {
        return effectiveEndDate(book).isBefore(today) ? BookStatus.COMPLETED : BookStatus.IN_PROGRESS;
    }
}
