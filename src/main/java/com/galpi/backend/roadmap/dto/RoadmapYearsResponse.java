package com.galpi.backend.roadmap.dto;

import java.util.List;

/** 2.2.1 연도 목록. years는 올해 기준 과거 5년 ~ 미래 5년, 오름차순 11개. */
public record RoadmapYearsResponse(int currentYear, List<YearItem> years) {

    /** @param hasRecord 그 해와 기간이 겹치는 책(ETC 제외)이 있는지 */
    public record YearItem(int year, boolean hasRecord) {
    }
}
