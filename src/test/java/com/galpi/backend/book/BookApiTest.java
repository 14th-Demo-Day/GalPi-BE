package com.galpi.backend.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.galpi.backend.attachment.entity.Attachment;
import com.galpi.backend.attachment.repository.AttachmentRepository;
import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.Category;
import com.galpi.backend.book.entity.CoverColor;
import com.galpi.backend.book.repository.BookRepository;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;
import com.galpi.backend.page.repository.BookPageRepository;
import com.galpi.backend.support.ApiTestSupport;
import com.galpi.backend.user.entity.User;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class BookApiTest extends ApiTestSupport {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private BookPageRepository bookPageRepository;

    @Autowired
    private AttachmentRepository attachmentRepository;

    private User me;
    private User other;

    @BeforeEach
    void setUp() {
        me = createUser("me");
        other = createUser("other");
    }

    // ===== 1.2 새 책 만들기 =====

    @Test
    void 새_책을_만들면_첫_빈_속지도_함께_생긴다() throws Exception {
        String body = createBook(Map.of("title", "멋사 데모데이", "startDate", "2026-09-01",
                "endDate", "2026-12-20", "category", "CLUB", "firstPageType", "INSIGHT"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("CREATED"))
                .andExpect(jsonPath("$.message").value("책이 생성되었습니다."))
                .andExpect(jsonPath("$.data.bookId").isNumber())
                .andExpect(jsonPath("$.data.firstPageId").isNumber())
                .andReturn().getResponse().getContentAsString();

        long firstPageId = jsonMapper.readTree(body).get("data").get("firstPageId").asLong();
        BookPage firstPage = bookPageRepository.findById(firstPageId).orElseThrow();
        assertThat(firstPage.getPageNo()).isEqualTo(1);
        assertThat(firstPage.getPageType()).isEqualTo(PageType.INSIGHT);

        long bookId = jsonMapper.readTree(body).get("data").get("bookId").asLong();
        assertThat(bookRepository.findById(bookId).orElseThrow().getCoverColor()).isNotNull();
    }

    @Test
    void 책장_목록에_저장된_표지_색이_내려간다() throws Exception {
        bookRepository.save(Book.create(me, "책", Category.CLUB, LocalDate.of(2026, 9, 1), null, CoverColor.CREAM));

        mockMvc.perform(as(me, get("/api/books")))
                .andExpect(jsonPath("$.data[0].coverColor").value("CREAM"));
    }

    @Test
    void 책_정보를_수정해도_표지_색은_그대로다() throws Exception {
        Book book = bookRepository.save(
                Book.create(me, "책", Category.CLUB, LocalDate.of(2026, 9, 1), null, CoverColor.SAGE));

        mockMvc.perform(as(me, patch("/api/books/{bookId}", book.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "바뀐 책", "startDate", "2026-10-01", "category", "STUDY"))))
                .andExpect(status().isOk());

        flushAndClear();
        assertThat(bookRepository.findById(book.getId()).orElseThrow().getCoverColor()).isEqualTo(CoverColor.SAGE);
    }

    @Test
    void 종료일_없이_만들_수_있다() throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of("title", "책", "startDate", "2026-10-01",
                "category", "STUDY", "firstPageType", "MEMO"));
        body.put("endDate", null);

        createBook(body).andExpect(status().isCreated());
    }

    @Test
    void 책_이름은_공백_포함_12자까지_된다() throws Exception {
        createBook(bookBody("브랜드 서포터즈 활동기")) // 12자
                .andExpect(status().isCreated());
    }

    @Test
    void 책_이름이_12자를_넘으면_400_INVALID_TITLE_LENGTH() throws Exception {
        createBook(bookBody("브랜드 서포터즈 활동기록"))  // 13자
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TITLE_LENGTH"));
    }

    @Test
    void 책_이름이_비어_있으면_400_INVALID_TITLE_LENGTH() throws Exception {
        createBook(bookBody("   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TITLE_LENGTH"));
    }

    @Test
    void 종료일이_시작일보다_빠르면_400_INVALID_DATE_RANGE() throws Exception {
        createBook(Map.of("title", "책", "startDate", "2026-10-01", "endDate", "2026-09-30",
                "category", "CLUB", "firstPageType", "ACTIVITY"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_DATE_RANGE"));
    }

    @Test
    void 시작일과_종료일이_같은_날은_된다() throws Exception {
        createBook(Map.of("title", "책", "startDate", "2026-10-01", "endDate", "2026-10-01",
                "category", "CLUB", "firstPageType", "ACTIVITY"))
                .andExpect(status().isCreated());
    }

    @Test
    void 시작일이나_카테고리가_없으면_400_INVALID_INPUT() throws Exception {
        createBook(Map.of("title", "책", "category", "CLUB", "firstPageType", "ACTIVITY"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        createBook(Map.of("title", "책", "startDate", "2026-10-01", "firstPageType", "ACTIVITY"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void 없는_카테고리_값이면_400_INVALID_INPUT() throws Exception {
        createBook(Map.of("title", "책", "startDate", "2026-10-01", "category", "SPORTS",
                "firstPageType", "ACTIVITY"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    // ===== 1.1 책장 조회·정렬 =====

    @Test
    void 책이_없으면_빈_목록() throws Exception {
        mockMvc.perform(as(me, get("/api/books")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    void 기본_정렬은_최신순이고_내_책만_보인다() throws Exception {
        Book older = saveBook(me, "오래된", Category.CLUB, LocalDate.of(2026, 3, 1));
        Book newer = saveBook(me, "최신", Category.STUDY, LocalDate.of(2026, 9, 1));
        saveBook(other, "남의 책", Category.CLUB, LocalDate.of(2026, 10, 1));

        mockMvc.perform(as(me, get("/api/books")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].bookId").value(contains(newer.getId().intValue(), older.getId().intValue())))
                .andExpect(jsonPath("$.data[0].title").value("최신"))
                .andExpect(jsonPath("$.data[0].category").value("STUDY"))
                .andExpect(jsonPath("$.data[0].startDate").value("2026-09-01"))
                .andExpect(jsonPath("$.data[0].createdAt").isString());
    }

    @Test
    void 시작일이_같으면_최신순은_id_내림차순_오래된_순은_id_오름차순() throws Exception {
        LocalDate sameDay = LocalDate.of(2026, 9, 1);
        Book first = saveBook(me, "먼저", Category.CLUB, sameDay);
        Book second = saveBook(me, "나중", Category.CLUB, sameDay);

        mockMvc.perform(as(me, get("/api/books").param("sort", "LATEST")))
                .andExpect(jsonPath("$.data[*].bookId").value(contains(second.getId().intValue(), first.getId().intValue())));
        mockMvc.perform(as(me, get("/api/books").param("sort", "OLDEST")))
                .andExpect(jsonPath("$.data[*].bookId").value(contains(first.getId().intValue(), second.getId().intValue())));
    }

    @Test
    void 활동_분야_순은_카테고리_순서_그다음_시작일_내림차순() throws Exception {
        Book etc = saveBook(me, "기타", Category.ETC, LocalDate.of(2026, 12, 1));
        Book clubOld = saveBook(me, "동아리1", Category.CLUB, LocalDate.of(2026, 1, 1));
        Book external = saveBook(me, "대외", Category.EXTERNAL, LocalDate.of(2026, 5, 1));
        Book clubNew = saveBook(me, "동아리2", Category.CLUB, LocalDate.of(2026, 6, 1));
        Book study = saveBook(me, "학습", Category.STUDY, LocalDate.of(2026, 2, 1));

        mockMvc.perform(as(me, get("/api/books").param("sort", "CATEGORY")))
                .andExpect(jsonPath("$.data[*].bookId").value(contains(
                        external.getId().intValue(), clubNew.getId().intValue(), clubOld.getId().intValue(),
                        study.getId().intValue(), etc.getId().intValue())));
    }

    @Test
    void 없는_정렬_값이면_400_INVALID_INPUT() throws Exception {
        mockMvc.perform(as(me, get("/api/books").param("sort", "TITLE")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void 토큰이_없으면_401() throws Exception {
        mockMvc.perform(get("/api/books"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    // ===== 1.5.1 책 정보 조회 =====

    @Test
    void 책_정보와_속지_수를_조회한다() throws Exception {
        Book book = saveBook(me, "멋사 데모데이", Category.CLUB, LocalDate.of(2026, 9, 1));
        bookPageRepository.save(BookPage.createEmpty(book, PageType.ACTIVITY, 1));
        bookPageRepository.save(BookPage.createEmpty(book, PageType.MEMO, 2));

        mockMvc.perform(as(me, get("/api/books/{bookId}", book.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookId").value(book.getId()))
                .andExpect(jsonPath("$.data.title").value("멋사 데모데이"))
                .andExpect(jsonPath("$.data.category").value("CLUB"))
                .andExpect(jsonPath("$.data.endDate").isEmpty())
                .andExpect(jsonPath("$.data.pageCount").value(2));
    }

    @Test
    void 다른_사람의_책은_403_FORBIDDEN() throws Exception {
        Book othersBook = saveBook(other, "남의 책", Category.CLUB, LocalDate.of(2026, 9, 1));

        mockMvc.perform(as(me, get("/api/books/{bookId}", othersBook.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void 없는_책은_404_BOOK_NOT_FOUND() throws Exception {
        mockMvc.perform(as(me, get("/api/books/{bookId}", 999_999L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BOOK_NOT_FOUND"));
    }

    // ===== 1.5.1 책 정보 수정 =====

    @Test
    void 책_정보를_수정하고_종료일을_비울_수_있다() throws Exception {
        Book book = bookRepository.save(Book.create(me, "원래 이름", Category.CLUB,
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 12, 20)));
        Map<String, Object> body = new HashMap<>(Map.of("title", "바뀐 이름", "startDate", "2026-10-01",
                "category", "ETC"));
        body.put("endDate", null);

        mockMvc.perform(as(me, patch("/api/books/{bookId}", book.getId()))
                        .contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("바뀐 이름"))
                .andExpect(jsonPath("$.data.startDate").value("2026-10-01"))
                .andExpect(jsonPath("$.data.endDate").isEmpty())
                .andExpect(jsonPath("$.data.category").value("ETC"));

        flushAndClear();
        Book updated = bookRepository.findById(book.getId()).orElseThrow();
        assertThat(updated.getTitle()).isEqualTo("바뀐 이름");
        assertThat(updated.getEndDate()).isNull();
    }

    @Test
    void 수정할_때도_이름과_기간을_검증한다() throws Exception {
        Book book = saveBook(me, "책", Category.CLUB, LocalDate.of(2026, 9, 1));

        mockMvc.perform(as(me, patch("/api/books/{bookId}", book.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "", "startDate", "2026-09-01", "category", "CLUB"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TITLE_LENGTH"));

        mockMvc.perform(as(me, patch("/api/books/{bookId}", book.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "책", "startDate", "2026-09-01", "endDate", "2026-08-31",
                                "category", "CLUB"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_DATE_RANGE"));
    }

    @Test
    void 다른_사람의_책은_수정할_수_없다() throws Exception {
        Book othersBook = saveBook(other, "남의 책", Category.CLUB, LocalDate.of(2026, 9, 1));

        mockMvc.perform(as(me, patch("/api/books/{bookId}", othersBook.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "가로채기", "startDate", "2026-09-01", "category", "CLUB"))))
                .andExpect(status().isForbidden());
    }

    // ===== 1.5.1 책 삭제 =====

    @Test
    void 책을_삭제하면_속지와_첨부도_함께_삭제된다() throws Exception {
        Book book = saveBook(me, "삭제할 책", Category.CLUB, LocalDate.of(2026, 9, 1));
        BookPage page = bookPageRepository.save(BookPage.createEmpty(book, PageType.ACTIVITY, 1));
        attachmentRepository.save(Attachment.create(page, "a.pdf", "uploads/a.pdf", "application/pdf", 10L));
        Book keep = saveBook(me, "남길 책", Category.CLUB, LocalDate.of(2026, 9, 1));
        BookPage keepPage = bookPageRepository.save(BookPage.createEmpty(keep, PageType.MEMO, 1));

        mockMvc.perform(as(me, delete("/api/books/{bookId}", book.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("책이 삭제되었습니다."))
                .andExpect(jsonPath("$.data").isEmpty());

        flushAndClear();
        assertThat(bookRepository.findById(book.getId())).isEmpty();
        assertThat(bookPageRepository.findById(page.getId())).isEmpty();
        assertThat(attachmentRepository.count()).isZero();
        assertThat(bookRepository.findById(keep.getId())).isPresent();
        assertThat(bookPageRepository.findById(keepPage.getId())).isPresent();
    }

    @Test
    void 다른_사람의_책은_삭제할_수_없다() throws Exception {
        Book othersBook = saveBook(other, "남의 책", Category.CLUB, LocalDate.of(2026, 9, 1));

        mockMvc.perform(as(me, delete("/api/books/{bookId}", othersBook.getId())))
                .andExpect(status().isForbidden());

        flushAndClear();
        assertThat(bookRepository.findById(othersBook.getId())).isPresent();
    }

    private Map<String, Object> bookBody(String title) {
        return Map.of("title", title, "startDate", "2026-10-01", "category", "CLUB", "firstPageType", "ACTIVITY");
    }

    private ResultActions createBook(Map<String, Object> body) throws Exception {
        return mockMvc.perform(as(me, post("/api/books"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(body)));
    }

    private Book saveBook(User owner, String title, Category category, LocalDate startDate) {
        return bookRepository.save(Book.create(owner, title, category, startDate, null));
    }
}
