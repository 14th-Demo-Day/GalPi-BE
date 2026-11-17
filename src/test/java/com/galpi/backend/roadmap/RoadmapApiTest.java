package com.galpi.backend.roadmap;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.Category;
import com.galpi.backend.book.repository.BookRepository;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;
import com.galpi.backend.page.repository.BookPageRepository;
import com.galpi.backend.support.ApiTestSupport;
import com.galpi.backend.user.entity.User;
import java.time.Clock;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class RoadmapApiTest extends ApiTestSupport {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private BookPageRepository bookPageRepository;

    @Autowired
    private Clock clock;

    private User me;
    private User other;

    @BeforeEach
    void setUp() {
        me = createUser("me");
        other = createUser("other");
    }

    // ===== 2.1 연간 로드맵 =====

    @Test
    void 연간_로드맵은_5개_카테고리_행이_항상_같은_순서로_온다() throws Exception {
        mockMvc.perform(as(me, get("/api/roadmap").param("year", "2026")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.year").value(2026))
                .andExpect(jsonPath("$.data.rows[*].category").value(contains(
                        "EXTERNAL", "CAMPUS", "CLUB", "CONTEST", "STUDY")))
                .andExpect(jsonPath("$.data.rows[0].laneCount").value(0))
                .andExpect(jsonPath("$.data.rows[0].bars", hasSize(0)));
    }

    @Test
    void 겹치는_막대는_다른_줄에_배치하고_ETC와_남의_책은_빠진다() throws Exception {
        Book demo = save(me, "멋사 데모데이", Category.CLUB, "2026-09-01", "2026-12-20");
        Book research = save(me, "ISSUE 리서치", Category.CLUB, "2026-10-01", "2026-11-30");
        Book study = save(me, "UX 스터디", Category.STUDY, "2026-03-01", null);
        save(me, "기타 활동", Category.ETC, "2026-05-01", "2026-06-01");
        save(other, "남의 책", Category.CLUB, "2026-01-01", "2026-12-31");

        mockMvc.perform(as(me, get("/api/roadmap").param("year", "2026")))
                .andExpect(jsonPath("$.data.rows[2].category").value("CLUB"))
                .andExpect(jsonPath("$.data.rows[2].laneCount").value(2))
                .andExpect(jsonPath("$.data.rows[2].bars[0].bookId").value(demo.getId()))
                .andExpect(jsonPath("$.data.rows[2].bars[0].title").value("멋사 데모데이"))
                .andExpect(jsonPath("$.data.rows[2].bars[0].startDate").value("2026-09-01"))
                .andExpect(jsonPath("$.data.rows[2].bars[0].endDate").value("2026-12-20"))
                .andExpect(jsonPath("$.data.rows[2].bars[0].lane").value(0))
                .andExpect(jsonPath("$.data.rows[2].bars[1].bookId").value(research.getId()))
                .andExpect(jsonPath("$.data.rows[2].bars[1].lane").value(1))
                .andExpect(jsonPath("$.data.rows[4].bars[0].bookId").value(study.getId()))
                .andExpect(jsonPath("$.data.rows[4].bars[0].endDate").isEmpty())
                .andExpect(jsonPath("$.data.rows[*].bars[*].title").value(contains(
                        "멋사 데모데이", "ISSUE 리서치", "UX 스터디")));
    }

    @Test
    void 연도에_걸친_책은_양쪽_연도에_모두_나온다() throws Exception {
        Book span = save(me, "동아리 매거진", Category.CLUB, "2026-09-01", "2027-02-28");
        save(me, "작년 책", Category.CLUB, "2025-01-01", "2025-12-31");

        mockMvc.perform(as(me, get("/api/roadmap").param("year", "2026")))
                .andExpect(jsonPath("$.data.rows[2].bars", hasSize(1)))
                .andExpect(jsonPath("$.data.rows[2].bars[0].bookId").value(span.getId()));
        mockMvc.perform(as(me, get("/api/roadmap").param("year", "2027")))
                .andExpect(jsonPath("$.data.rows[2].bars[0].bookId").value(span.getId()));
    }

    @Test
    void year가_없으면_400_INVALID_INPUT() throws Exception {
        mockMvc.perform(as(me, get("/api/roadmap")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    // ===== 2.1.3 책 상세 패널 =====

    @Test
    void 책_상세_패널은_상태와_속지_수를_준다() throws Exception {
        Book done = save(me, "해커톤", Category.CONTEST, "2020-09-27", "2020-10-27");
        bookPageRepository.save(BookPage.createEmpty(done, PageType.ACTIVITY, 1));
        bookPageRepository.save(BookPage.createEmpty(done, PageType.MEMO, 2));
        Book ongoing = save(me, "동아리 매거진", Category.CLUB, "2026-09-01", "2099-02-28");

        mockMvc.perform(as(me, get("/api/roadmap/books/{bookId}", done.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookId").value(done.getId()))
                .andExpect(jsonPath("$.data.title").value("해커톤"))
                .andExpect(jsonPath("$.data.category").value("CONTEST"))
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.startDate").value("2020-09-27"))
                .andExpect(jsonPath("$.data.endDate").value("2020-10-27"))
                .andExpect(jsonPath("$.data.pageCount").value(2));
        mockMvc.perform(as(me, get("/api/roadmap/books/{bookId}", ongoing.getId())))
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));
    }

    @Test
    void 다른_사람의_책은_403_없는_책은_404() throws Exception {
        Book othersBook = save(other, "남의 책", Category.CLUB, "2026-01-01", null);

        mockMvc.perform(as(me, get("/api/roadmap/books/{bookId}", othersBook.getId())))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(me, get("/api/roadmap/books/{bookId}", 999_999L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BOOK_NOT_FOUND"));
    }

    // ===== 2.2.1 연도 목록 =====

    @Test
    void 연도_목록은_과거_5년부터_미래_5년까지_11개이고_기록_여부를_표시한다() throws Exception {
        int thisYear = LocalDate.now(clock).getYear();
        save(me, "올해 책", Category.CLUB, thisYear + "-03-01", thisYear + "-04-01");
        save(me, "작년부터 올해", Category.STUDY, (thisYear - 2) + "-12-01", (thisYear - 1) + "-01-31");
        save(me, "기타는 제외", Category.ETC, (thisYear + 3) + "-01-01", null);

        mockMvc.perform(as(me, get("/api/roadmap/years")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentYear").value(thisYear))
                .andExpect(jsonPath("$.data.years", hasSize(11)))
                .andExpect(jsonPath("$.data.years[0].year").value(thisYear - 5))
                .andExpect(jsonPath("$.data.years[10].year").value(thisYear + 5))
                .andExpect(jsonPath("$.data.years[*].hasRecord").value(contains(
                        false, false, false, true, true, true, false, false, false, false, false)));
    }

    // ===== 2.2.2 분기별 조회·검색 =====

    @Test
    void 분기와_겹치는_책을_시작일_순으로_전부_준다() throws Exception {
        Book magazine = save(me, "동아리 매거진", Category.CLUB, "2026-09-01", "2027-02-28");
        Book contest = save(me, "영상 공모전", Category.CONTEST, "2026-09-15", "2026-11-30");
        Book brand = save(me, "브랜드 서포터즈", Category.EXTERNAL, "2026-09-01", "2026-12-31");
        Book endsOnFirstDay = save(me, "분기 첫날 종료", Category.STUDY, "2026-05-01", "2026-07-01");
        save(me, "분기 전 종료", Category.STUDY, "2026-05-01", "2026-06-30");
        save(me, "다음 분기", Category.STUDY, "2026-10-01", null);
        save(me, "기타", Category.ETC, "2026-08-01", "2026-08-31");

        mockMvc.perform(as(me, get("/api/roadmap/quarter").param("year", "2026").param("quarter", "3")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].bookId").value(contains(
                        endsOnFirstDay.getId().intValue(), magazine.getId().intValue(),
                        brand.getId().intValue(), contest.getId().intValue())))
                .andExpect(jsonPath("$.data[1].title").value("동아리 매거진"))
                .andExpect(jsonPath("$.data[1].category").value("CLUB"))
                .andExpect(jsonPath("$.data[1].endDate").value("2027-02-28"));
    }

    @Test
    void 책_이름으로_대소문자_무시하고_부분_검색한다() throws Exception {
        save(me, "UX 디자인 스터디", Category.STUDY, "2026-07-01", "2026-08-01");
        save(me, "멋사 데모데이", Category.CLUB, "2026-07-01", "2026-08-01");

        mockMvc.perform(as(me, get("/api/roadmap/quarter")
                        .param("year", "2026").param("quarter", "3").param("keyword", "ux")))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].title").value("UX 디자인 스터디"));
        mockMvc.perform(as(me, get("/api/roadmap/quarter")
                        .param("year", "2026").param("quarter", "3").param("keyword", "독서")))
                .andExpect(jsonPath("$.data", hasSize(0)));
        mockMvc.perform(as(me, get("/api/roadmap/quarter")
                        .param("year", "2026").param("quarter", "3").param("keyword", "  ")))
                .andExpect(jsonPath("$.data", hasSize(2)));
    }

    @Test
    void quarter가_1에서_4_밖이거나_없으면_400_INVALID_INPUT() throws Exception {
        mockMvc.perform(as(me, get("/api/roadmap/quarter").param("year", "2026").param("quarter", "5")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        mockMvc.perform(as(me, get("/api/roadmap/quarter").param("year", "2026").param("quarter", "0")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(as(me, get("/api/roadmap/quarter").param("year", "2026")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    private Book save(User owner, String title, Category category, String start, String end) {
        return bookRepository.save(Book.create(owner, title, category, LocalDate.parse(start),
                end == null ? null : LocalDate.parse(end)));
    }
}
