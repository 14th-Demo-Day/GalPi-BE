package com.galpi.backend.roadmap.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.Category;
import com.galpi.backend.roadmap.service.LaneAssigner.Placement;
import com.galpi.backend.roadmap.service.LaneAssigner.Result;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class LaneAssignerTest {

    private long nextId = 1;

    @Test
    void 책이_없으면_줄도_없다() {
        Result result = LaneAssigner.assign(List.of());

        assertThat(result.laneCount()).isZero();
        assertThat(result.placements()).isEmpty();
    }

    @Test
    void 겹치지_않으면_모두_0번_줄() {
        Book a = book("2026-01-01", "2026-02-28");
        Book b = book("2026-03-01", "2026-05-31");
        Book c = book("2026-09-01", "2026-12-20");

        Result result = LaneAssigner.assign(List.of(c, a, b));

        assertThat(lanes(result)).containsEntry(a, 0).containsEntry(b, 0).containsEntry(c, 0);
        assertThat(result.laneCount()).isEqualTo(1);
    }

    @Test
    void 기간이_겹치면_다음_줄에_둔다() {
        Book clubDemo = book("2026-09-01", "2026-12-20");
        Book issueResearch = book("2026-10-01", "2026-11-30");

        Result result = LaneAssigner.assign(List.of(clubDemo, issueResearch));

        assertThat(lanes(result)).containsEntry(clubDemo, 0).containsEntry(issueResearch, 1);
        assertThat(result.laneCount()).isEqualTo(2);
    }

    @Test
    void 앞_막대가_끝나는_날_시작하면_겹친_것으로_본다() {
        Book a = book("2026-01-01", "2026-03-31");
        Book b = book("2026-03-31", "2026-05-31");

        assertThat(lanes(LaneAssigner.assign(List.of(a, b)))).containsEntry(b, 1);
    }

    @Test
    void 앞_막대가_끝난_다음_날_시작하면_같은_줄을_쓴다() {
        Book a = book("2026-01-01", "2026-03-31");
        Book b = book("2026-04-01", "2026-05-31");

        assertThat(lanes(LaneAssigner.assign(List.of(a, b)))).containsEntry(b, 0);
    }

    @Test
    void 비어_있는_가장_낮은_줄을_다시_쓴다() {
        Book a = book("2026-01-01", "2026-01-10"); // 0
        Book b = book("2026-01-05", "2026-01-31"); // 1
        Book c = book("2026-01-08", "2026-02-15"); // 2
        Book d = book("2026-01-20", "2026-01-25"); // 0번 줄이 1/10에 끝나서 0
        Book e = book("2026-02-01", "2026-02-10"); // 1번 줄(1/31 끝)이 비어 있음, 0번 줄은 1/25 끝 → 가장 낮은 0

        Map<Book, Integer> lanes = lanes(LaneAssigner.assign(List.of(e, d, c, b, a)));

        assertThat(lanes).containsEntry(a, 0).containsEntry(b, 1).containsEntry(c, 2)
                .containsEntry(d, 0).containsEntry(e, 0);
    }

    @Test
    void 종료일이_없으면_분기_마지막_날까지_겹침을_계산한다() {
        Book noEnd = book("2026-10-01", null);          // 실효 종료일 12/31
        Book december = book("2026-12-31", "2027-01-15");
        Book nextYear = book("2027-01-01", "2027-01-15");

        Map<Book, Integer> lanes = lanes(LaneAssigner.assign(List.of(noEnd, december, nextYear)));

        assertThat(lanes).containsEntry(noEnd, 0).containsEntry(december, 1).containsEntry(nextYear, 0);
    }

    @Test
    void 시작일이_같으면_bookId_순서로_배치한다() {
        Book first = book("2026-09-01", "2026-09-30");
        Book second = book("2026-09-01", "2026-09-30");

        Result result = LaneAssigner.assign(List.of(second, first));

        assertThat(result.placements()).extracting(Placement::book).containsExactly(first, second);
        assertThat(lanes(result)).containsEntry(first, 0).containsEntry(second, 1);
    }

    private Book book(String start, String end) {
        Book book = Book.create(null, "책", Category.CLUB, LocalDate.parse(start), end == null ? null : LocalDate.parse(end));
        ReflectionTestUtils.setField(book, "id", nextId++);
        return book;
    }

    private Map<Book, Integer> lanes(Result result) {
        return result.placements().stream().collect(Collectors.toMap(Placement::book, Placement::lane));
    }
}
