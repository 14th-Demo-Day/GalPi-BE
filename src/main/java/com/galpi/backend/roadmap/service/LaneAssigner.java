package com.galpi.backend.roadmap.service;

import com.galpi.backend.book.entity.Book;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 같은 카테고리 안에서 기간이 겹치는 막대를 서로 다른 줄(lane)에 배치한다.
 *
 * <p>규칙 (그리디):
 * <ol>
 *   <li>시작일 오름차순으로 정렬한다 (같으면 bookId 오름차순)</li>
 *   <li>각 막대를, 그 줄의 마지막 막대 실효 종료일보다 시작일이 늦은 줄 중 가장 낮은 줄에 둔다</li>
 *   <li>그런 줄이 없으면 새 줄을 만든다</li>
 * </ol>
 * 앞 막대의 종료일과 다음 막대의 시작일이 같은 날이면 겹친 것으로 보고 다른 줄에 둔다.
 */
public final class LaneAssigner {

    private LaneAssigner() {
    }

    public static Result assign(List<Book> books) {
        List<Book> sorted = books.stream()
                .sorted(Comparator.comparing(Book::getStartDate).thenComparing(Book::getId))
                .toList();

        List<LocalDate> laneEnds = new ArrayList<>();
        List<Placement> placements = new ArrayList<>();
        for (Book book : sorted) {
            int lane = findLane(laneEnds, book.getStartDate());
            LocalDate end = RoadmapPeriod.effectiveEndDate(book);
            if (lane == laneEnds.size()) {
                laneEnds.add(end);
            } else {
                laneEnds.set(lane, end);
            }
            placements.add(new Placement(book, lane));
        }
        return new Result(placements, laneEnds.size());
    }

    private static int findLane(List<LocalDate> laneEnds, LocalDate startDate) {
        for (int lane = 0; lane < laneEnds.size(); lane++) {
            if (startDate.isAfter(laneEnds.get(lane))) {
                return lane;
            }
        }
        return laneEnds.size();
    }

    /** @param placements 시작일 오름차순 */
    public record Result(List<Placement> placements, int laneCount) {
    }

    public record Placement(Book book, int lane) {
    }
}
