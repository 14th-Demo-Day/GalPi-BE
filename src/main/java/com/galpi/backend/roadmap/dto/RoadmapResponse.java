package com.galpi.backend.roadmap.dto;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.Category;
import com.galpi.backend.roadmap.service.LaneAssigner;
import java.time.LocalDate;
import java.util.List;

/** 2.1 연간 로드맵. rows는 항상 5개 카테고리(ETC 제외) 순서. */
public record RoadmapResponse(int year, List<Row> rows) {

    /**
     * @param laneCount 그 카테고리의 줄 수 (행 높이 조절용). 책이 없으면 0
     */
    public record Row(Category category, int laneCount, List<Bar> bars) {

        public static Row of(Category category, LaneAssigner.Result result) {
            List<Bar> bars = result.placements().stream()
                    .map(p -> Bar.of(p.book(), p.lane()))
                    .toList();
            return new Row(category, result.laneCount(), bars);
        }
    }

    /**
     * @param endDate 원래 종료일 (없으면 null. 그리기는 시작일이 속한 분기까지)
     * @param lane    그 카테고리에서 몇 번째 줄에 그릴지 (0부터)
     */
    public record Bar(Long bookId, String title, LocalDate startDate, LocalDate endDate, int lane) {

        static Bar of(Book book, int lane) {
            return new Bar(book.getId(), book.getTitle(), book.getStartDate(), book.getEndDate(), lane);
        }
    }
}
