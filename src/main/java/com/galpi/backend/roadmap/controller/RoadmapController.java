package com.galpi.backend.roadmap.controller;

import com.galpi.backend.global.common.ApiResponse;
import com.galpi.backend.global.security.LoginUser;
import com.galpi.backend.roadmap.dto.QuarterBookResponse;
import com.galpi.backend.roadmap.dto.RoadmapBookResponse;
import com.galpi.backend.roadmap.dto.RoadmapResponse;
import com.galpi.backend.roadmap.dto.RoadmapYearsResponse;
import com.galpi.backend.roadmap.service.RoadmapService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/roadmap")
@RequiredArgsConstructor
public class RoadmapController {

    private static final int MIN_YEAR = 1;
    private static final int MAX_YEAR = 9999;

    private final RoadmapService roadmapService;

    /** 2.1 연간 로드맵 */
    @GetMapping
    public ApiResponse<RoadmapResponse> getYearlyRoadmap(
            @LoginUser Long userId,
            @RequestParam @Min(MIN_YEAR) @Max(MAX_YEAR) int year) {
        return ApiResponse.ok(roadmapService.getYearlyRoadmap(userId, year));
    }

    /** 2.1.3 책 상세 패널 (2.4.1 공용) */
    @GetMapping("/books/{bookId}")
    public ApiResponse<RoadmapBookResponse> getBookPanel(@LoginUser Long userId, @PathVariable Long bookId) {
        return ApiResponse.ok(roadmapService.getBookPanel(userId, bookId));
    }

    /** 2.2.1 연도 목록 */
    @GetMapping("/years")
    public ApiResponse<RoadmapYearsResponse> getYears(@LoginUser Long userId) {
        return ApiResponse.ok(roadmapService.getYears(userId));
    }

    /** 2.2.2 분기별 조회·검색 (2.3.1 검색, 2.3.2 검색어 지우기 공용) */
    @GetMapping("/quarter")
    public ApiResponse<List<QuarterBookResponse>> getQuarterBooks(
            @LoginUser Long userId,
            @RequestParam @Min(MIN_YEAR) @Max(MAX_YEAR) int year,
            @RequestParam @Min(1) @Max(4) int quarter,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(roadmapService.getQuarterBooks(userId, year, quarter, keyword));
    }
}
