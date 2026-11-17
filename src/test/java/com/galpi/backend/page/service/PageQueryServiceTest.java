package com.galpi.backend.page.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.galpi.backend.attachment.entity.Attachment;
import com.galpi.backend.attachment.repository.AttachmentRepository;
import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.Category;
import com.galpi.backend.book.repository.BookRepository;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;
import com.galpi.backend.page.repository.BookPageRepository;
import com.galpi.backend.page.service.PageQueryService.PageWithAttachments;
import com.galpi.backend.support.ApiTestSupport;
import com.galpi.backend.user.entity.User;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class PageQueryServiceTest extends ApiTestSupport {

    private static final String TWENTY = "가".repeat(20);

    @Autowired
    private PageQueryService pageQueryService;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private BookPageRepository bookPageRepository;

    @Autowired
    private AttachmentRepository attachmentRepository;

    @Test
    void 유효_기록이_있는_내_책만_최신순으로_돌려준다() {
        User me = createUser("me");
        User other = createUser("other");
        Book older = saveBook(me, "오래된", LocalDate.of(2026, 3, 1));
        Book newer = saveBook(me, "최신", LocalDate.of(2026, 9, 1));
        Book shortRecord = saveBook(me, "짧은 기록", LocalDate.of(2026, 10, 1));
        Book othersBook = saveBook(other, "남의 책", LocalDate.of(2026, 5, 1));

        saveActivity(older, 1, TWENTY);
        saveActivity(newer, 1, TWENTY);
        saveActivity(newer, 2, TWENTY); // 같은 책에 유효 속지 2장 → 책은 한 번만
        saveActivity(shortRecord, 1, "짧음");
        saveActivity(othersBook, 1, TWENTY);
        flushAndClear();

        List<Book> books = pageQueryService.findBooksWithValidRecord(me.getId());

        assertThat(books).extracting(Book::getId).containsExactly(newer.getId(), older.getId());
        assertThat(pageQueryService.findValidRecordPages(me.getId())).hasSize(3);
    }

    @Test
    void 책의_속지를_번호_순서로_첨부와_함께_돌려준다() {
        User me = createUser("me");
        Book book = saveBook(me, "책", LocalDate.of(2026, 9, 1));
        BookPage second = bookPageRepository.save(BookPage.createEmpty(book, PageType.MEMO, 2));
        BookPage first = bookPageRepository.save(BookPage.createEmpty(book, PageType.ACTIVITY, 1));
        attachmentRepository.save(Attachment.create(first, "a.pdf", "uploads/a.pdf", "application/pdf", 1L));
        attachmentRepository.save(Attachment.create(first, "b.png", "uploads/b.png", "image/png", 1L));
        flushAndClear();

        List<PageWithAttachments> result = pageQueryService.findPagesWithAttachments(book.getId());

        assertThat(result).extracting(r -> r.page().getId()).containsExactly(first.getId(), second.getId());
        assertThat(result.get(0).attachments()).extracting(Attachment::getOriginalName).containsExactly("a.pdf", "b.png");
        assertThat(result.get(1).attachments()).isEmpty();
    }

    private Book saveBook(User owner, String title, LocalDate startDate) {
        return bookRepository.save(Book.create(owner, title, Category.CLUB, startDate, null));
    }

    private void saveActivity(Book book, int pageNo, String text) {
        BookPage page = BookPage.createEmpty(book, PageType.ACTIVITY, pageNo);
        page.writeContent(Map.of("task", text, "action", text, "result", text));
        bookPageRepository.save(page);
    }
}
