package com.galpi.backend.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;

class UserApiTest extends ApiTestSupport {

    private static final String CURRENT = "pass1234!";

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private BookPageRepository bookPageRepository;

    @Autowired
    private AttachmentRepository attachmentRepository;

    private User me;

    @BeforeEach
    void setUp() {
        me = userRepository.save(User.create("galpi01", passwordEncoder.encode(CURRENT)));
    }

    // ===== 4.1 내 정보 조회 =====

    @Test
    void 내_정보는_아이디와_기록_유무를_준다() throws Exception {
        mockMvc.perform(as(me, get("/api/users/me")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(me.getId()))
                .andExpect(jsonPath("$.data.loginId").value("galpi01"))
                .andExpect(jsonPath("$.data.hasRecords").value(false));

        bookRepository.save(Book.create(me, "책", Category.ETC, LocalDate.of(2026, 1, 1), null));

        mockMvc.perform(as(me, get("/api/users/me")))
                .andExpect(jsonPath("$.data.hasRecords").value(true));
    }

    @Test
    void 토큰이_없으면_401() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    // ===== 4.1.2 비밀번호 변경 =====

    @Test
    void 비밀번호를_바꾸면_새_비밀번호로만_맞는다() throws Exception {
        changePassword(CURRENT, "newpass5678@", "newpass5678@")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("비밀번호가 변경되었습니다."))
                .andExpect(jsonPath("$.data").isEmpty());

        flushAndClear();
        String stored = userRepository.findById(me.getId()).orElseThrow().getPassword();
        assertThat(passwordEncoder.matches("newpass5678@", stored)).isTrue();
        assertThat(passwordEncoder.matches(CURRENT, stored)).isFalse();
    }

    @Test
    void 현재_비밀번호가_틀리면_400_WRONG_CURRENT_PASSWORD() throws Exception {
        changePassword("wrong1234!", "newpass5678@", "newpass5678@")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_CURRENT_PASSWORD"));
    }

    @Test
    void 새_비밀번호가_규칙에_맞지_않으면_400_INVALID_PASSWORD_FORMAT() throws Exception {
        changePassword(CURRENT, "abcdefgh", "abcdefgh")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PASSWORD_FORMAT"));
    }

    @Test
    void 확인값이_다르면_400_PASSWORD_CONFIRM_MISMATCH() throws Exception {
        changePassword(CURRENT, "newpass5678@", "newpass5678#")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PASSWORD_CONFIRM_MISMATCH"));
    }

    @Test
    void 현재_비밀번호부터_검사한다() throws Exception {
        changePassword("wrong1234!", "abc", "different")
                .andExpect(jsonPath("$.code").value("WRONG_CURRENT_PASSWORD"));
        changePassword(CURRENT, "abc", "different")
                .andExpect(jsonPath("$.code").value("INVALID_PASSWORD_FORMAT"));
    }

    @Test
    void 현재_비밀번호가_비어_있으면_400_INVALID_INPUT() throws Exception {
        changePassword("", "newpass5678@", "newpass5678@")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    // ===== 4.2.1 기록 초기화 =====

    @Test
    void 기록을_초기화하면_내_책_속지_첨부만_지워지고_계정은_남는다() throws Exception {
        Book book = bookRepository.save(Book.create(me, "책", Category.CLUB, LocalDate.of(2026, 1, 1), null));
        BookPage page = bookPageRepository.save(BookPage.createEmpty(book, PageType.ACTIVITY, 1));
        attachmentRepository.save(Attachment.create(page, "a.pdf", "a.pdf", "application/pdf", 1L));
        bookRepository.save(Book.create(me, "책2", Category.ETC, LocalDate.of(2026, 2, 1), null));
        User other = createUser("other");
        Book othersBook = bookRepository.save(Book.create(other, "남의 책", Category.CLUB, LocalDate.of(2026, 1, 1), null));
        bookPageRepository.save(BookPage.createEmpty(othersBook, PageType.MEMO, 1));

        mockMvc.perform(as(me, delete("/api/users/me/records")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("기록이 초기화되었습니다."))
                .andExpect(jsonPath("$.data").isEmpty());

        flushAndClear();
        assertThat(bookRepository.findAllByUserId(me.getId())).isEmpty();
        assertThat(attachmentRepository.count()).isZero();
        assertThat(userRepository.findById(me.getId())).isPresent();
        assertThat(bookRepository.findAllByUserId(other.getId())).hasSize(1);
        assertThat(bookPageRepository.countByBookId(othersBook.getId())).isEqualTo(1);

        mockMvc.perform(as(me, get("/api/users/me")))
                .andExpect(jsonPath("$.data.hasRecords").value(false));
    }

    @Test
    void 기록이_없어도_초기화는_성공한다() throws Exception {
        mockMvc.perform(as(me, delete("/api/users/me/records")))
                .andExpect(status().isOk());
    }

    private ResultActions changePassword(String current, String newPassword, String confirm) throws Exception {
        return mockMvc.perform(as(me, patch("/api/users/me/password"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("currentPassword", current, "newPassword", newPassword,
                        "newPasswordConfirm", confirm))));
    }
}
