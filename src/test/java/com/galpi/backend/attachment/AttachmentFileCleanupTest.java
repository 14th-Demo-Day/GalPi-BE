package com.galpi.backend.attachment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.galpi.backend.attachment.repository.AttachmentRepository;
import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.Category;
import com.galpi.backend.book.repository.BookRepository;
import com.galpi.backend.global.file.FileProperties;
import com.galpi.backend.global.security.JwtProvider;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;
import com.galpi.backend.page.repository.BookPageRepository;
import com.galpi.backend.support.ApiTestSupport;
import com.galpi.backend.user.entity.User;
import com.galpi.backend.user.repository.UserRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

/**
 * 파일은 DB 커밋 후에 지워지므로, 이 테스트는 롤백하지 않고 실제로 커밋한다.
 * 끝나면 만든 데이터를 직접 지운다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = ApiTestSupport.TEST_UPLOAD_DIR_PROPERTY)
class AttachmentFileCleanupTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private BookPageRepository bookPageRepository;

    @Autowired
    private AttachmentRepository attachmentRepository;

    @Autowired
    private FileProperties fileProperties;

    private User me;
    private Book book;
    private BookPage page;

    @BeforeEach
    void setUp() {
        me = userRepository.save(User.create("cleanup-user", "hash"));
        book = bookRepository.save(Book.create(me, "책", Category.CLUB, LocalDate.of(2026, 9, 1), null));
        page = bookPageRepository.save(BookPage.createEmpty(book, PageType.ACTIVITY, 1));
    }

    @AfterEach
    void cleanUp() {
        attachmentRepository.deleteAllInBatch();
        bookPageRepository.deleteAllInBatch();
        bookRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    @Test
    void 첨부를_삭제하면_커밋_후_파일도_지워진다() throws Exception {
        Path file = upload();

        mockMvc.perform(as(delete("/api/attachments/{id}", attachmentRepository.findAll().getFirst().getId())))
                .andExpect(status().isOk());

        assertThat(Files.exists(file)).isFalse();
    }

    @Test
    void 속지를_삭제하면_첨부_파일도_지워진다() throws Exception {
        bookPageRepository.save(BookPage.createEmpty(book, PageType.MEMO, 2)); // 마지막 속지가 아니게
        Path file = upload();

        mockMvc.perform(as(delete("/api/pages/{pageId}", page.getId()))).andExpect(status().isOk());

        assertThat(Files.exists(file)).isFalse();
    }

    @Test
    void 책을_삭제하면_첨부_파일도_지워진다() throws Exception {
        Path file = upload();

        mockMvc.perform(as(delete("/api/books/{bookId}", book.getId()))).andExpect(status().isOk());

        assertThat(Files.exists(file)).isFalse();
    }

    @Test
    void 다른_사람이_삭제하려다_실패하면_파일은_남는다() throws Exception {
        Path file = upload();
        User other = userRepository.save(User.create("cleanup-other", "hash"));

        mockMvc.perform(delete("/api/books/{bookId}", book.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(other.getId())))
                .andExpect(status().isForbidden());

        assertThat(Files.exists(file)).isTrue();
    }

    private Path upload() throws Exception {
        String body = mockMvc.perform(as(multipart("/api/pages/{pageId}/attachments", page.getId())
                        .file(new MockMultipartFile("file", "a.pdf", "application/pdf", new byte[]{1, 2, 3}))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long attachmentId = jsonMapper.readTree(body).get("data").get("attachmentId").asLong();
        String key = attachmentRepository.findById(attachmentId).orElseThrow().getFileUrl();
        Path path = Path.of(fileProperties.uploadDir()).toAbsolutePath().resolve(key);
        assertThat(Files.exists(path)).isTrue();
        return path;
    }

    private <B extends AbstractMockHttpServletRequestBuilder<B>> B as(B request) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(me.getId()));
    }
}
