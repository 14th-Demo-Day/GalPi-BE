package com.galpi.backend.page;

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

class PageApiTest extends ApiTestSupport {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private BookPageRepository bookPageRepository;

    @Autowired
    private AttachmentRepository attachmentRepository;

    private User me;
    private User other;
    private Book book;

    @BeforeEach
    void setUp() {
        me = createUser("me");
        other = createUser("other");
        book = bookRepository.save(Book.create(me, "브랜드 서포터즈", Category.EXTERNAL,
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 30)));
    }

    // ===== 1.3.1 속지 조회 =====

    @Test
    void 속지를_조회하면_책_정보_내용_첨부가_함께_온다() throws Exception {
        BookPage page = savePage(PageType.ACTIVITY, 1);
        page.writeContent(Map.of("situation", "첫 소개 콘텐츠를 준비", "task", "기획"));
        savePage(PageType.MEMO, 2);
        attachmentRepository.save(Attachment.create(page, "콘텐츠_구성안.pdf", "uploads/a.pdf", "application/pdf", 2048L));
        flushAndClear();

        mockMvc.perform(as(me, get("/api/pages/{pageId}", page.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pageId").value(page.getId()))
                .andExpect(jsonPath("$.data.bookId").value(book.getId()))
                .andExpect(jsonPath("$.data.bookTitle").value("브랜드 서포터즈"))
                .andExpect(jsonPath("$.data.category").value("EXTERNAL"))
                .andExpect(jsonPath("$.data.pageCount").value(2))
                .andExpect(jsonPath("$.data.pageType").value("ACTIVITY"))
                .andExpect(jsonPath("$.data.pageNo").value(1))
                .andExpect(jsonPath("$.data.activityStartDate").value("2026-10-01"))
                .andExpect(jsonPath("$.data.activityEndDate").value("2026-12-30"))
                .andExpect(jsonPath("$.data.createdAt").isString())
                .andExpect(jsonPath("$.data.updatedAt").isString())
                .andExpect(jsonPath("$.data.content.situation").value("첫 소개 콘텐츠를 준비"))
                .andExpect(jsonPath("$.data.content.task").value("기획"))
                .andExpect(jsonPath("$.data.content.action").isEmpty())
                .andExpect(jsonPath("$.data.content.result").isEmpty())
                .andExpect(jsonPath("$.data.content.memo").doesNotExist())
                .andExpect(jsonPath("$.data.attachments", hasSize(1)))
                .andExpect(jsonPath("$.data.attachments[0].originalName").value("콘텐츠_구성안.pdf"))
                .andExpect(jsonPath("$.data.attachments[0].contentType").value("application/pdf"))
                .andExpect(jsonPath("$.data.attachments[0].size").value(2048));
    }

    @Test
    void 인사이트와_메모_속지는_자기_유형의_항목만_내려간다() throws Exception {
        BookPage insight = savePage(PageType.INSIGHT, 1);
        BookPage memo = savePage(PageType.MEMO, 2);

        mockMvc.perform(as(me, get("/api/pages/{pageId}", insight.getId())))
                .andExpect(jsonPath("$.data.content.motive").isEmpty())
                .andExpect(jsonPath("$.data.content.etc").isEmpty())
                .andExpect(jsonPath("$.data.content.situation").doesNotExist());
        mockMvc.perform(as(me, get("/api/pages/{pageId}", memo.getId())))
                .andExpect(jsonPath("$.data.content.memo").isEmpty())
                .andExpect(jsonPath("$.data.content.motive").doesNotExist());
    }

    @Test
    void 다른_사람의_속지는_403_없는_속지는_404() throws Exception {
        Book othersBook = bookRepository.save(Book.create(other, "남의 책", Category.CLUB, LocalDate.of(2026, 1, 1), null));
        BookPage othersPage = bookPageRepository.save(BookPage.createEmpty(othersBook, PageType.MEMO, 1));

        mockMvc.perform(as(me, get("/api/pages/{pageId}", othersPage.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mockMvc.perform(as(me, get("/api/pages/{pageId}", 999_999L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PAGE_NOT_FOUND"));
    }

    // ===== 1.3.6 작성 완료 =====

    @Test
    void 작성_완료하면_내용이_저장되고_조회_형식으로_응답한다() throws Exception {
        BookPage page = savePage(PageType.ACTIVITY, 1);

        mockMvc.perform(as(me, patch("/api/pages/{pageId}", page.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("content", Map.of(
                                "situation", "데모데이 준비 중", "task", "백엔드 API 설계",
                                "action", "", "result", "연동 완료")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pageId").value(page.getId()))
                .andExpect(jsonPath("$.data.content.task").value("백엔드 API 설계"))
                .andExpect(jsonPath("$.data.content.action").value(""))
                .andExpect(jsonPath("$.data.attachments", hasSize(0)));

        flushAndClear();
        BookPage saved = bookPageRepository.findById(page.getId()).orElseThrow();
        assertThat(saved.getSituation()).isEqualTo("데모데이 준비 중");
        assertThat(saved.getResult()).isEqualTo("연동 완료");
    }

    @Test
    void 보내지_않은_항목은_비워진다() throws Exception {
        BookPage page = savePage(PageType.INSIGHT, 1);
        page.writeContent(Map.of("motive", "계기", "idea", "아이디어"));
        flushAndClear();

        mockMvc.perform(as(me, patch("/api/pages/{pageId}", page.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("content", Map.of("motive", "바뀐 계기")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.motive").value("바뀐 계기"))
                .andExpect(jsonPath("$.data.content.idea").isEmpty());
    }

    @Test
    void null_값도_저장할_수_있다() throws Exception {
        BookPage page = savePage(PageType.MEMO, 1);
        Map<String, Object> content = new HashMap<>();
        content.put("memo", null);

        mockMvc.perform(as(me, patch("/api/pages/{pageId}", page.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("content", content))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.memo").isEmpty());
    }

    @Test
    void 속지_유형에_없는_항목이면_400_INVALID_INPUT이고_저장되지_않는다() throws Exception {
        BookPage page = savePage(PageType.ACTIVITY, 1);

        mockMvc.perform(as(me, patch("/api/pages/{pageId}", page.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("content", Map.of("situation", "상황", "motive", "인사이트 항목")))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("motive")));

        flushAndClear();
        assertThat(bookPageRepository.findById(page.getId()).orElseThrow().getSituation()).isNull();
    }

    @Test
    void content가_없으면_400_INVALID_INPUT() throws Exception {
        BookPage page = savePage(PageType.ACTIVITY, 1);

        mockMvc.perform(as(me, patch("/api/pages/{pageId}", page.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void 한_항목이_10000자를_넘으면_400_INVALID_INPUT() throws Exception {
        BookPage page = savePage(PageType.MEMO, 1);

        mockMvc.perform(as(me, patch("/api/pages/{pageId}", page.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("content", Map.of("memo", "가".repeat(10_001))))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void 다른_사람의_속지는_작성할_수_없다() throws Exception {
        Book othersBook = bookRepository.save(Book.create(other, "남의 책", Category.CLUB, LocalDate.of(2026, 1, 1), null));
        BookPage othersPage = bookPageRepository.save(BookPage.createEmpty(othersBook, PageType.MEMO, 1));

        mockMvc.perform(as(me, patch("/api/pages/{pageId}", othersPage.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("content", Map.of("memo", "가로채기")))))
                .andExpect(status().isForbidden());
    }

    // ===== 1.3.7 속지 삭제 =====

    @Test
    void 속지를_삭제하면_첨부도_삭제되고_책은_남는다() throws Exception {
        BookPage target = savePage(PageType.ACTIVITY, 1);
        BookPage remain = savePage(PageType.MEMO, 2);
        attachmentRepository.save(Attachment.create(target, "a.pdf", "uploads/a.pdf", "application/pdf", 1L));
        attachmentRepository.save(Attachment.create(remain, "b.pdf", "uploads/b.pdf", "application/pdf", 1L));

        mockMvc.perform(as(me, delete("/api/pages/{pageId}", target.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("속지가 삭제되었습니다."))
                .andExpect(jsonPath("$.data.bookId").value(book.getId()))
                .andExpect(jsonPath("$.data.bookDeleted").value(false));

        flushAndClear();
        assertThat(bookPageRepository.findById(target.getId())).isEmpty();
        assertThat(bookPageRepository.findById(remain.getId())).isPresent();
        assertThat(bookRepository.findById(book.getId())).isPresent();
        assertThat(attachmentRepository.findAll()).extracting(Attachment::getOriginalName).containsExactly("b.pdf");
    }

    @Test
    void 마지막_속지를_삭제하면_책도_함께_삭제된다() throws Exception {
        BookPage last = savePage(PageType.ACTIVITY, 1);
        attachmentRepository.save(Attachment.create(last, "a.pdf", "uploads/a.pdf", "application/pdf", 1L));

        mockMvc.perform(as(me, delete("/api/pages/{pageId}", last.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("마지막 속지가 삭제되어 책도 함께 삭제되었습니다."))
                .andExpect(jsonPath("$.data.bookId").value(book.getId()))
                .andExpect(jsonPath("$.data.bookDeleted").value(true));

        flushAndClear();
        assertThat(bookRepository.findById(book.getId())).isEmpty();
        assertThat(attachmentRepository.count()).isZero();
    }

    @Test
    void 다른_사람의_속지는_삭제할_수_없다() throws Exception {
        Book othersBook = bookRepository.save(Book.create(other, "남의 책", Category.CLUB, LocalDate.of(2026, 1, 1), null));
        BookPage othersPage = bookPageRepository.save(BookPage.createEmpty(othersBook, PageType.MEMO, 1));

        mockMvc.perform(as(me, delete("/api/pages/{pageId}", othersPage.getId())))
                .andExpect(status().isForbidden());

        flushAndClear();
        assertThat(bookPageRepository.findById(othersPage.getId())).isPresent();
    }

    // ===== 1.4.1 속지 목록 =====

    @Test
    void 속지_목록은_번호_순서이고_내용_전체와_속지_수를_준다() throws Exception {
        BookPage third = savePage(PageType.MEMO, 3);
        BookPage first = savePage(PageType.ACTIVITY, 1);
        first.writeContent(Map.of("situation", "상황 설명"));
        BookPage second = savePage(PageType.INSIGHT, 2);
        flushAndClear();

        mockMvc.perform(as(me, get("/api/books/{bookId}/pages", book.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookId").value(book.getId()))
                .andExpect(jsonPath("$.data.bookTitle").value("브랜드 서포터즈"))
                .andExpect(jsonPath("$.data.activityStartDate").value("2026-10-01"))
                .andExpect(jsonPath("$.data.activityEndDate").value("2026-12-30"))
                .andExpect(jsonPath("$.data.pageCount").value(3))
                .andExpect(jsonPath("$.data.pages[*].pageId").value(contains(
                        first.getId().intValue(), second.getId().intValue(), third.getId().intValue())))
                .andExpect(jsonPath("$.data.pages[0].pageType").value("ACTIVITY"))
                .andExpect(jsonPath("$.data.pages[0].pageNo").value(1))
                .andExpect(jsonPath("$.data.pages[0].content.situation").value("상황 설명"))
                .andExpect(jsonPath("$.data.pages[0].createdAt").isString());
    }

    @Test
    void 다른_사람의_책의_속지_목록은_403() throws Exception {
        Book othersBook = bookRepository.save(Book.create(other, "남의 책", Category.CLUB, LocalDate.of(2026, 1, 1), null));

        mockMvc.perform(as(me, get("/api/books/{bookId}/pages", othersBook.getId())))
                .andExpect(status().isForbidden());
    }

    // ===== 1.4.2 속지 추가 =====

    @Test
    void 속지를_추가하면_가장_큰_번호_다음_번호를_받는다() throws Exception {
        savePage(PageType.ACTIVITY, 1);
        savePage(PageType.MEMO, 3); // 2번이 삭제된 상태

        String body = mockMvc.perform(as(me, post("/api/books/{bookId}/pages", book.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("pageType", "INSIGHT"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("CREATED"))
                .andExpect(jsonPath("$.message").value("속지가 생성되었습니다."))
                .andExpect(jsonPath("$.data.pageId").isNumber())
                .andExpect(jsonPath("$.data.pageNo").value(4))
                .andReturn().getResponse().getContentAsString();

        long pageId = jsonMapper.readTree(body).get("data").get("pageId").asLong();
        assertThat(bookPageRepository.findById(pageId).orElseThrow().getPageType()).isEqualTo(PageType.INSIGHT);
    }

    @Test
    void 속지_유형이_없으면_400_INVALID_INPUT() throws Exception {
        mockMvc.perform(as(me, post("/api/books/{bookId}/pages", book.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void 다른_사람의_책에는_속지를_추가할_수_없다() throws Exception {
        Book othersBook = bookRepository.save(Book.create(other, "남의 책", Category.CLUB, LocalDate.of(2026, 1, 1), null));

        mockMvc.perform(as(me, post("/api/books/{bookId}/pages", othersBook.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("pageType", "MEMO"))))
                .andExpect(status().isForbidden());
    }

    private BookPage savePage(PageType pageType, int pageNo) {
        return bookPageRepository.save(BookPage.createEmpty(book, pageType, pageNo));
    }
}
