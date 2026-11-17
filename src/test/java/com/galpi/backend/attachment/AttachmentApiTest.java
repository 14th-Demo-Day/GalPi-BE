package com.galpi.backend.attachment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.galpi.backend.attachment.entity.Attachment;
import com.galpi.backend.attachment.repository.AttachmentRepository;
import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.Category;
import com.galpi.backend.book.repository.BookRepository;
import com.galpi.backend.global.file.FileProperties;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;
import com.galpi.backend.page.repository.BookPageRepository;
import com.galpi.backend.support.ApiTestSupport;
import com.galpi.backend.user.entity.User;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

class AttachmentApiTest extends ApiTestSupport {

    private static final byte[] PDF_BYTES = "%PDF-1.4 test".getBytes(StandardCharsets.UTF_8);

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private BookPageRepository bookPageRepository;

    @Autowired
    private AttachmentRepository attachmentRepository;

    @Autowired
    private FileProperties fileProperties;

    private User me;
    private User other;
    private BookPage page;

    @BeforeEach
    void setUp() {
        me = createUser("me");
        other = createUser("other");
        Book book = bookRepository.save(Book.create(me, "책", Category.CLUB, LocalDate.of(2026, 9, 1), null));
        page = bookPageRepository.save(BookPage.createEmpty(book, PageType.ACTIVITY, 1));
    }

    // ===== 업로드 =====

    @Test
    void 파일을_올리면_201과_첨부_정보를_주고_UUID_이름으로_저장된다() throws Exception {
        upload(me, page, file("회의록.pdf", PDF_BYTES))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("CREATED"))
                .andExpect(jsonPath("$.message").value("파일이 첨부되었습니다."))
                .andExpect(jsonPath("$.data.attachmentId").isNumber())
                .andExpect(jsonPath("$.data.originalName").value("회의록.pdf"))
                .andExpect(jsonPath("$.data.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.data.size").value(PDF_BYTES.length));

        Attachment saved = attachmentRepository.findAll().getFirst();
        assertThat(saved.getFileUrl()).matches("[0-9a-f\\-]{36}\\.pdf");
        assertThat(Files.readAllBytes(storedPath(saved))).isEqualTo(PDF_BYTES);
    }

    @Test
    void 속지_조회에_올린_첨부가_보인다() throws Exception {
        upload(me, page, file("사진.png", new byte[]{1, 2, 3})).andExpect(status().isCreated());

        mockMvc.perform(as(me, get("/api/pages/{pageId}", page.getId())))
                .andExpect(jsonPath("$.data.attachments[0].originalName").value("사진.png"))
                .andExpect(jsonPath("$.data.attachments[0].contentType").value("image/png"));
    }

    @Test
    void 허용하지_않는_형식은_400_UNSUPPORTED_FILE_TYPE() throws Exception {
        upload(me, page, file("virus.exe", new byte[]{1}))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FILE_TYPE"));
        assertThat(attachmentRepository.count()).isZero();
    }

    @Test
    void 용량이_10MB를_넘으면_413_FILE_TOO_LARGE() throws Exception {
        upload(me, page, file("big.pdf", new byte[10 * 1024 * 1024 + 1]))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.code").value("FILE_TOO_LARGE"));
    }

    @Test
    void 속지에_이미_10개면_400_ATTACHMENT_LIMIT_EXCEEDED() throws Exception {
        for (int i = 0; i < 10; i++) {
            attachmentRepository.save(Attachment.create(page, i + ".pdf", "k" + i + ".pdf", "application/pdf", 1L));
        }

        upload(me, page, file("11번째.pdf", PDF_BYTES))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ATTACHMENT_LIMIT_EXCEEDED"));
    }

    @Test
    void 빈_파일이나_file_필드가_없으면_400_INVALID_INPUT() throws Exception {
        upload(me, page, file("empty.pdf", new byte[0]))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        mockMvc.perform(as(me, multipart("/api/pages/{pageId}/attachments", page.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void 다른_사람의_속지에는_403_없는_속지는_404() throws Exception {
        upload(other, page, file("a.pdf", PDF_BYTES))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(as(me, multipart("/api/pages/{pageId}/attachments", 999_999L).file(file("a.pdf", PDF_BYTES))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PAGE_NOT_FOUND"));
    }

    // ===== 다운로드 =====

    @Test
    void 다운로드하면_파일_자체와_한글_파일명이_내려간다() throws Exception {
        long attachmentId = uploadAndGetId(file("회의록.pdf", PDF_BYTES));

        mockMvc.perform(as(me, get("/api/attachments/{attachmentId}/download", attachmentId)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attachment")))
                // "회의록.pdf"의 UTF-8 퍼센트 인코딩
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        containsString("filename*=UTF-8''%ED%9A%8C%EC%9D%98%EB%A1%9D.pdf")))
                .andExpect(content().bytes(PDF_BYTES));
    }

    @Test
    void 다른_사람의_첨부는_403_없는_첨부는_404() throws Exception {
        long attachmentId = uploadAndGetId(file("a.pdf", PDF_BYTES));

        mockMvc.perform(as(other, get("/api/attachments/{attachmentId}/download", attachmentId)))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(me, get("/api/attachments/{attachmentId}/download", 999_999L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ATTACHMENT_NOT_FOUND"));
    }

    @Test
    void 기록은_있는데_파일이_없으면_404_ATTACHMENT_NOT_FOUND() throws Exception {
        Attachment orphan = attachmentRepository.save(
                Attachment.create(page, "a.pdf", "no-such-file.pdf", "application/pdf", 1L));

        mockMvc.perform(as(me, get("/api/attachments/{attachmentId}/download", orphan.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ATTACHMENT_NOT_FOUND"));
    }

    // ===== 삭제 =====

    @Test
    void 첨부를_삭제하면_기록이_없어진다() throws Exception {
        long attachmentId = uploadAndGetId(file("a.pdf", PDF_BYTES));

        mockMvc.perform(as(me, delete("/api/attachments/{attachmentId}", attachmentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("첨부가 삭제되었습니다."))
                .andExpect(jsonPath("$.data").isEmpty());

        flushAndClear();
        assertThat(attachmentRepository.findById(attachmentId)).isEmpty();
    }

    @Test
    void 다른_사람의_첨부는_삭제할_수_없다() throws Exception {
        long attachmentId = uploadAndGetId(file("a.pdf", PDF_BYTES));

        mockMvc.perform(as(other, delete("/api/attachments/{attachmentId}", attachmentId)))
                .andExpect(status().isForbidden());
        assertThat(attachmentRepository.findById(attachmentId)).isPresent();
    }

    private MockMultipartFile file(String name, byte[] bytes) {
        return new MockMultipartFile("file", name, "application/octet-stream", bytes);
    }

    private ResultActions upload(User user, BookPage target, MockMultipartFile file) throws Exception {
        return mockMvc.perform(as(user, multipart("/api/pages/{pageId}/attachments", target.getId()).file(file)));
    }

    private long uploadAndGetId(MockMultipartFile file) throws Exception {
        String body = upload(me, page, file).andReturn().getResponse().getContentAsString();
        return jsonMapper.readTree(body).get("data").get("attachmentId").asLong();
    }

    private Path storedPath(Attachment attachment) {
        return Path.of(fileProperties.uploadDir()).toAbsolutePath().resolve(attachment.getFileUrl());
    }
}
