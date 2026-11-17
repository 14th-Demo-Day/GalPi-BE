package com.galpi.backend.roadmap.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.BookStatus;
import com.galpi.backend.book.entity.Category;
import java.time.LocalDate;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

class RoadmapPeriodTest {

    @ParameterizedTest(name = "시작일 {0} → 실효 종료일 {1}")
    @CsvSource({
            "2026-01-01, 2026-03-31",
            "2026-03-31, 2026-03-31",
            "2026-04-01, 2026-06-30",
            "2026-08-15, 2026-09-30",
            "2026-10-01, 2026-12-31",
            "2026-12-31, 2026-12-31",
            "2028-02-29, 2028-03-31"
    })
    void 종료일이_없으면_시작일이_속한_분기의_마지막_날(LocalDate start, LocalDate expected) {
        assertThat(RoadmapPeriod.effectiveEndDate(start, null)).isEqualTo(expected);
    }

    @Test
    void 종료일이_있으면_그대로_쓴다() {
        assertThat(RoadmapPeriod.effectiveEndDate(LocalDate.of(2026, 10, 1), LocalDate.of(2027, 2, 28)))
                .isEqualTo(LocalDate.of(2027, 2, 28));
    }

    @Test
    void 분기_범위() {
        assertThat(RoadmapPeriod.quarterStart(2026, 1)).isEqualTo(LocalDate.of(2026, 1, 1));
        assertThat(RoadmapPeriod.quarterEnd(2026, 1)).isEqualTo(LocalDate.of(2026, 3, 31));
        assertThat(RoadmapPeriod.quarterStart(2026, 4)).isEqualTo(LocalDate.of(2026, 10, 1));
        assertThat(RoadmapPeriod.quarterEnd(2026, 4)).isEqualTo(LocalDate.of(2026, 12, 31));
    }

    @ParameterizedTest(name = "[{0} ~ {1}] vs 3분기 → {2}")
    @CsvSource(nullValues = "null", value = {
            "2026-06-01, 2026-07-01, true",   // 분기 첫날에 끝남
            "2026-09-30, 2026-12-01, true",   // 분기 마지막 날에 시작
            "2026-06-01, 2026-06-30, false",  // 분기 전날에 끝남
            "2026-10-01, 2026-12-01, false",  // 분기 다음 날에 시작
            "2026-01-01, 2026-12-31, true",   // 분기를 감쌈
            "2026-08-01, 2026-08-02, true",   // 분기 안
            "2026-05-01, null, false",        // 종료일 없음 → 6/30까지
            "2026-09-30, null, true"          // 종료일 없음 → 9/30까지
    })
    void 기간이_하루라도_겹치면_포함(LocalDate start, LocalDate end, boolean expected) {
        Book book = Book.create(null, "책", Category.CLUB, start, end);

        assertThat(RoadmapPeriod.overlaps(book, LocalDate.of(2026, 7, 1), LocalDate.of(2026, 9, 30)))
                .isEqualTo(expected);
    }

    @Test
    void 실효_종료일이_오늘보다_이전이면_COMPLETED_오늘이면_IN_PROGRESS() {
        LocalDate today = LocalDate.of(2026, 11, 17);
        Book endedYesterday = Book.create(null, "책", Category.CLUB, LocalDate.of(2026, 9, 1), today.minusDays(1));
        Book endsToday = Book.create(null, "책", Category.CLUB, LocalDate.of(2026, 9, 1), today);
        Book noEndInThisQuarter = Book.create(null, "책", Category.CLUB, LocalDate.of(2026, 10, 1), null);
        Book noEndLastQuarter = Book.create(null, "책", Category.CLUB, LocalDate.of(2026, 7, 1), null);

        assertThat(RoadmapPeriod.statusOf(endedYesterday, today)).isEqualTo(BookStatus.COMPLETED);
        assertThat(RoadmapPeriod.statusOf(endsToday, today)).isEqualTo(BookStatus.IN_PROGRESS);
        assertThat(RoadmapPeriod.statusOf(noEndInThisQuarter, today)).isEqualTo(BookStatus.IN_PROGRESS);
        assertThat(RoadmapPeriod.statusOf(noEndLastQuarter, today)).isEqualTo(BookStatus.COMPLETED);
    }
}
