package com.galpi.backend.global;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.galpi.backend.attachment.entity.Attachment;
import com.galpi.backend.attachment.repository.AttachmentRepository;
import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.Category;
import com.galpi.backend.book.repository.BookRepository;
import com.galpi.backend.global.config.JpaAuditingConfig;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;
import com.galpi.backend.page.repository.BookPageRepository;
import com.galpi.backend.user.entity.User;
import com.galpi.backend.user.repository.UserRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * 엔티티 매핑 확인. local 프로필의 H2(MySQL 모드)를 그대로 사용한다.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
class EntityMappingTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private BookPageRepository bookPageRepository;

    @Autowired
    private AttachmentRepository attachmentRepository;

    @Test
    void 회원_책_속지_첨부를_저장하고_다시_조회할_수_있다() {
        User user = userRepository.save(User.create("galpi01", "$2a$10$hash"));
        Book book = bookRepository.save(Book.create(user, "멋사 데모데이", Category.CLUB,
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 12, 20)));
        BookPage page = bookPageRepository.save(BookPage.createEmpty(book, PageType.ACTIVITY, 1));
        Attachment attachment = attachmentRepository.save(
                Attachment.create(page, "회의록.pdf", "uploads/uuid.pdf", "application/pdf", 204_800L));
        em.flush();
        em.clear();

        Book foundBook = bookRepository.findById(book.getId()).orElseThrow();
        assertThat(foundBook.getTitle()).isEqualTo("멋사 데모데이");
        assertThat(foundBook.getCategory()).isEqualTo(Category.CLUB);
        assertThat(foundBook.getEndDate()).isEqualTo(LocalDate.of(2026, 12, 20));
        assertThat(foundBook.isOwnedBy(user.getId())).isTrue();
        assertThat(foundBook.isOwnedBy(user.getId() + 1)).isFalse();
        assertThat(foundBook.getCreatedAt()).isNotNull();
        assertThat(foundBook.getUpdatedAt()).isNotNull();

        BookPage foundPage = bookPageRepository.findById(page.getId()).orElseThrow();
        assertThat(foundPage.getPageType()).isEqualTo(PageType.ACTIVITY);
        assertThat(foundPage.getPageNo()).isEqualTo(1);
        assertThat(foundPage.getBook().getId()).isEqualTo(book.getId());
        assertThat(foundPage.getSituation()).isNull();
        assertThat(foundPage.getCreatedAt()).isNotNull();

        Attachment foundAttachment = attachmentRepository.findById(attachment.getId()).orElseThrow();
        assertThat(foundAttachment.getOriginalName()).isEqualTo("회의록.pdf");
        assertThat(foundAttachment.getSize()).isEqualTo(204_800L);
        assertThat(foundAttachment.getPage().getId()).isEqualTo(page.getId());
        assertThat(foundAttachment.getCreatedAt()).isNotNull();

        assertThat(userRepository.findByLoginId("galpi01")).isPresent();
        assertThat(userRepository.existsByLoginId("nobody")).isFalse();
    }

    @Test
    void Enum은_문자열로_저장된다() {
        User user = userRepository.save(User.create("galpi01", "hash"));
        Book book = bookRepository.save(Book.create(user, "책", Category.CONTEST, LocalDate.of(2026, 1, 1), null));
        bookPageRepository.save(BookPage.createEmpty(book, PageType.INSIGHT, 1));
        em.flush();

        Object category = em.getEntityManager()
                .createNativeQuery("select category from book where id = " + book.getId())
                .getSingleResult();
        Object pageType = em.getEntityManager()
                .createNativeQuery("select page_type from book_page where book_id = " + book.getId())
                .getSingleResult();
        assertThat(category).isEqualTo("CONTEST");
        assertThat(pageType).isEqualTo("INSIGHT");
    }

    @Test
    void 종료일_없이_책을_저장할_수_있다() {
        User user = userRepository.save(User.create("galpi01", "hash"));
        Book book = bookRepository.save(Book.create(user, "책", Category.STUDY, LocalDate.of(2026, 10, 1), null));
        em.flush();
        em.clear();

        assertThat(bookRepository.findById(book.getId()).orElseThrow().getEndDate()).isNull();
    }

    @Test
    void 아이디는_중복될_수_없다() {
        userRepository.saveAndFlush(User.create("galpi01", "hash"));

        assertThatThrownBy(() -> userRepository.saveAndFlush(User.create("galpi01", "hash2")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 같은_책에_같은_속지_번호는_중복될_수_없다() {
        User user = userRepository.save(User.create("galpi01", "hash"));
        Book book = bookRepository.save(Book.create(user, "책", Category.CLUB, LocalDate.of(2026, 1, 1), null));
        bookPageRepository.saveAndFlush(BookPage.createEmpty(book, PageType.ACTIVITY, 1));

        assertThatThrownBy(() -> bookPageRepository.saveAndFlush(BookPage.createEmpty(book, PageType.MEMO, 1)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 카테고리_선언_순서가_활동_분야_정렬_순서다() {
        assertThat(Category.values()).containsExactly(
                Category.EXTERNAL, Category.CAMPUS, Category.CLUB, Category.CONTEST, Category.STUDY, Category.ETC);
        assertThat(Category.ETC.isShownOnRoadmap()).isFalse();
        assertThat(Category.CLUB.isShownOnRoadmap()).isTrue();
    }
}
