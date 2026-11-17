package com.galpi.backend.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.Category;
import com.galpi.backend.book.repository.BookRepository;
import com.galpi.backend.support.ApiTestSupport;
import com.galpi.backend.user.entity.User;
import com.galpi.backend.user.service.UserRecordHandler;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/**
 * B가 UserRecordHandler 구현체를 추가했을 때 자동으로 연결되는지 확인한다 (가짜 B 구현체 사용).
 */
@Import(UserRecordHandlerTest.FakeHandlerConfig.class)
class UserRecordHandlerTest extends ApiTestSupport {

    @Autowired
    private FakeHandler fakeHandler;

    @Autowired
    private BookRepository bookRepository;

    private User me;

    @BeforeEach
    void setUp() {
        me = createUser("me");
        fakeHandler.reset();
    }

    @Test
    void 책이_없어도_B에_저장한_문장이_있으면_hasRecords는_true() throws Exception {
        fakeHandler.hasRecords = true;

        mockMvc.perform(as(me, get("/api/users/me")))
                .andExpect(jsonPath("$.data.hasRecords").value(true));
    }

    @Test
    void 기록_초기화는_B_데이터를_A_책보다_먼저_지운다() throws Exception {
        bookRepository.save(Book.create(me, "책", Category.CLUB, LocalDate.of(2026, 1, 1), null));

        mockMvc.perform(as(me, delete("/api/users/me/records"))).andExpect(status().isOk());

        assertThat(fakeHandler.deletedUserIds).containsExactly(me.getId());
        assertThat(fakeHandler.booksExistedWhenCalled).isTrue();
        assertThat(bookRepository.existsByUserId(me.getId())).isFalse();
    }

    @TestConfiguration
    static class FakeHandlerConfig {

        @Bean
        FakeHandler fakeHandler(BookRepository bookRepository) {
            return new FakeHandler(bookRepository);
        }
    }

    static class FakeHandler implements UserRecordHandler {

        private final BookRepository bookRepository;
        boolean hasRecords;
        boolean booksExistedWhenCalled;
        final List<Long> deletedUserIds = new ArrayList<>();

        FakeHandler(BookRepository bookRepository) {
            this.bookRepository = bookRepository;
        }

        void reset() {
            hasRecords = false;
            booksExistedWhenCalled = false;
            deletedUserIds.clear();
        }

        @Override
        public boolean hasRecords(Long userId) {
            return hasRecords;
        }

        @Override
        public void deleteAllByUser(Long userId) {
            booksExistedWhenCalled = bookRepository.existsByUserId(userId);
            deletedUserIds.add(userId);
        }
    }
}
