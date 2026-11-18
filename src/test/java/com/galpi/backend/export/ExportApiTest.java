package com.galpi.backend.export;

import com.galpi.backend.attachment.entity.Attachment;
import com.galpi.backend.attachment.repository.AttachmentRepository;
import com.galpi.backend.book.entity.Book;
import com.galpi.backend.book.entity.Category;
import com.galpi.backend.book.repository.BookRepository;
import com.galpi.backend.export.entity.ExportStatus;
import com.galpi.backend.export.repository.ExportJobRepository;
import com.galpi.backend.export.service.ExportProcessor;
import com.galpi.backend.global.file.FileStorage;
import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;
import com.galpi.backend.page.repository.BookPageRepository;
import com.galpi.backend.support.ApiTestSupport;
import com.galpi.backend.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 테스트는 트랜잭션을 롤백하므로 AFTER_COMMIT 비동기 처리가 돌지 않는다.
 * 대신 exportProcessor.process()를 직접 불러 생성 결과를 확인한다.
 */
class ExportApiTest extends ApiTestSupport {

    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private BookPageRepository bookPageRepository;
    @Autowired
    private AttachmentRepository attachmentRepository;
    @Autowired
    private ExportJobRepository exportJobRepository;
    @Autowired
    private ExportProcessor exportProcessor;
    @Autowired
    private FileStorage fileStorage;

    private User me;
    private User other;
    private Book book;
    private BookPage activity;
    private BookPage insight;

    @BeforeEach
    void setUp() {
        me = createUser("me");
        other = createUser("other");
        book = bookRepository.save(Book.create(me, "브랜드 서포터즈", Category.CLUB,
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 30)));

        activity = bookPageRepository.save(BookPage.createEmpty(book, PageType.ACTIVITY, 1));
        activity.writeContent(Map.of("situation", "방향이 정해지지 않았다.", "action", "게시물 10개를 분석했다."));

        insight = bookPageRepository.save(BookPage.createEmpty(book, PageType.INSIGHT, 2));
        insight.writeContent(Map.of("discovery", "개발 흐름을 알아야 한다."));
    }

    // ===== E1 요청 =====

    @Test
    void 요청하면_202와_PENDING_작업을_준다() throws Exception {
        requestExport(me, book, body("PDF", "ALL", null, null))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.exportId").isNumber())
                .andExpect(jsonPath("$.data.status").value("PENDING"));
    }

    @Test
    void 범위별_필수값이_없으면_400_INVALID_EXPORT_SCOPE() throws Exception {
        requestExport(me, book, body("PDF", "CURRENT", null, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_EXPORT_SCOPE"));

        requestExport(me, book, body("PDF", "SELECTED", null, List.of()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_EXPORT_SCOPE"));
    }

    @Test
    void 형식이_없으면_400_INVALID_INPUT() throws Exception {
        requestExport(me, book, body(null, "ALL", null, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void 다른_책의_속지를_고르면_404_PAGE_NOT_FOUND() throws Exception {
        Book otherBook = bookRepository.save(Book.create(me, "다른 책", Category.STUDY, LocalDate.of(2026, 1, 1), null));
        BookPage otherPage = bookPageRepository.save(BookPage.createEmpty(otherBook, PageType.MEMO, 1));

        requestExport(me, book, body("PDF", "SELECTED", null, List.of(activity.getId(), otherPage.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PAGE_NOT_FOUND"));
    }

    @Test
    void 다른_사람의_책은_403() throws Exception {
        requestExport(other, book, body("PDF", "ALL", null, null))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    // ===== 생성 → E2 조회 → E5 다운로드 =====

    @Test
    void PDF가_만들어지면_DONE과_파일명을_주고_다운로드된다() throws Exception {
        long exportId = requestAndGetId(body("PDF", "ALL", null, null));
        exportProcessor.process(exportId);

        mockMvc.perform(as(me, get("/api/exports/{exportId}", exportId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DONE"))
                .andExpect(jsonPath("$.data.bookTitle").value("브랜드 서포터즈"))
                .andExpect(jsonPath("$.data.pageIds[0]").value(activity.getId()))
                .andExpect(jsonPath("$.data.pageIds[1]").value(insight.getId()))
                .andExpect(jsonPath("$.data.document.fileName").value("브랜드_서포터즈_전체.pdf"))
                .andExpect(jsonPath("$.data.document.downloadUrl").value("/api/exports/" + exportId + "/download"));

        byte[] file = mockMvc.perform(as(me, get("/api/exports/{exportId}/download", exportId)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attachment")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(file, 0, 4)).isEqualTo("%PDF");
    }

    @Test
    void Word로_현재_속지를_내보내면_속지_유형이_파일명에_들어간다() throws Exception {
        long exportId = requestAndGetId(body("DOCX", "CURRENT", insight.getId(), null));
        exportProcessor.process(exportId);

        mockMvc.perform(as(me, get("/api/exports/{exportId}", exportId)))
                .andExpect(jsonPath("$.data.status").value("DONE"))
                .andExpect(jsonPath("$.data.pageIds.length()").value(1))
                .andExpect(jsonPath("$.data.document.fileName").value("브랜드_서포터즈_인사이트.docx"));

        byte[] file = mockMvc.perform(as(me, get("/api/exports/{exportId}/download", exportId)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(file, 0, 2)).isEqualTo("PK"); // docx는 zip 형식
    }

    @Test
    void 첨부_사진은_문서에_넣고_원본_목록은_따로_준다() throws Exception {
        saveAttachment(activity, "사진.png", "image/png", pngBytes());
        saveAttachment(activity, "구성안.pdf", "application/pdf", "%PDF-1.4".getBytes());

        long exportId = requestAndGetId(body("PDF", "SELECTED", null, List.of(activity.getId())));
        exportProcessor.process(exportId);

        mockMvc.perform(as(me, get("/api/exports/{exportId}", exportId)))
                .andExpect(jsonPath("$.data.status").value("DONE"))
                .andExpect(jsonPath("$.data.attachments.length()").value(2))
                .andExpect(jsonPath("$.data.attachments[0].originalName").value("사진.png"))
                .andExpect(jsonPath("$.data.attachments[0].downloadUrl", containsString("/api/attachments/")));
    }

    @Test
    void 사진이_깨져_있으면_FAILED와_실패_이유를_준다() throws Exception {
        saveAttachment(activity, "깨진.png", "image/png", new byte[]{1, 2, 3});

        long exportId = requestAndGetId(body("PDF", "ALL", null, null));
        exportProcessor.process(exportId);

        mockMvc.perform(as(me, get("/api/exports/{exportId}", exportId)))
                .andExpect(jsonPath("$.data.status").value("FAILED"))
                .andExpect(jsonPath("$.data.failReason").isNotEmpty())
                .andExpect(jsonPath("$.data.document").doesNotExist());
    }

    // ===== E3 취소 · E4 재시도 =====

    @Test
    void 취소하면_CANCELED가_되고_생성되지_않는다() throws Exception {
        long exportId = requestAndGetId(body("PDF", "ALL", null, null));

        mockMvc.perform(as(me, post("/api/exports/{exportId}/cancel", exportId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELED"));

        exportProcessor.process(exportId);
        assertThat(exportJobRepository.findById(exportId).orElseThrow().getStatus())
                .isEqualTo(ExportStatus.CANCELED);

        mockMvc.perform(as(me, post("/api/exports/{exportId}/cancel", exportId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EXPORT_NOT_CANCELABLE"));
    }

    @Test
    void 취소한_작업을_다시_시도하면_새_작업이_생긴다() throws Exception {
        long exportId = requestAndGetId(body("PDF", "SELECTED", null, List.of(insight.getId(), activity.getId())));
        mockMvc.perform(as(me, post("/api/exports/{exportId}/cancel", exportId)));

        String response = mockMvc.perform(as(me, post("/api/exports/{exportId}/retry", exportId)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        long newId = jsonMapper.readTree(response).path("data").path("exportId").asLong();
        assertThat(newId).isNotEqualTo(exportId);

        exportProcessor.process(newId);
        mockMvc.perform(as(me, get("/api/exports/{exportId}", newId)))
                .andExpect(jsonPath("$.data.status").value("DONE"))
                .andExpect(jsonPath("$.data.pageIds.length()").value(2))
                .andExpect(jsonPath("$.data.document.fileName").value("브랜드_서포터즈_선택_2장.pdf"));
    }

    @Test
    void 진행_중인_작업은_재시도할_수_없다() throws Exception {
        long exportId = requestAndGetId(body("PDF", "ALL", null, null));

        mockMvc.perform(as(me, post("/api/exports/{exportId}/retry", exportId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EXPORT_NOT_RETRYABLE"));
    }

    // ===== 예외 =====

    @Test
    void 완료_전에_다운로드하면_409_EXPORT_NOT_READY() throws Exception {
        long exportId = requestAndGetId(body("PDF", "ALL", null, null));

        mockMvc.perform(as(me, get("/api/exports/{exportId}/download", exportId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EXPORT_NOT_READY"));
    }

    @Test
    void 다른_사람의_작업은_403_없는_작업은_404() throws Exception {
        long exportId = requestAndGetId(body("PDF", "ALL", null, null));

        mockMvc.perform(as(other, get("/api/exports/{exportId}", exportId)))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(me, get("/api/exports/{exportId}", 999_999L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EXPORT_NOT_FOUND"));
    }

    // ===== 팀원 기능과의 연동 (@OnDelete) =====

    @Test
    void 책을_삭제하면_내보내기_작업도_함께_삭제된다() throws Exception {
        requestAndGetId(body("PDF", "SELECTED", null, List.of(activity.getId())));
        flushAndClear();

        mockMvc.perform(as(me, delete("/api/books/{bookId}", book.getId())))
                .andExpect(status().isOk());
        flushAndClear();

        assertThat(exportJobRepository.count()).isZero();
    }

    @Test
    void 선택한_속지를_삭제해도_작업은_남고_그_속지만_빠진다() throws Exception {
        long exportId = requestAndGetId(body("PDF", "SELECTED", null, List.of(activity.getId(), insight.getId())));
        flushAndClear();

        mockMvc.perform(as(me, delete("/api/pages/{pageId}", insight.getId())))
                .andExpect(status().isOk());
        flushAndClear();

        mockMvc.perform(as(me, get("/api/exports/{exportId}", exportId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pageIds.length()").value(1));
    }

    // ===== helpers =====

    private ResultActions requestExport(User user, Book target, Map<String, Object> body) throws Exception {
        return mockMvc.perform(as(user, post("/api/books/{bookId}/exports", target.getId()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(body)));
    }

    private long requestAndGetId(Map<String, Object> body) throws Exception {
        String response = requestExport(me, book, body)
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        return jsonMapper.readTree(response).path("data").path("exportId").asLong();
    }

    /** null 값은 키 자체를 빼서 "보내지 않음"을 흉내 낸다 */
    private Map<String, Object> body(String format, String scope, Long basePageId, List<Long> pageIds) {
        Map<String, Object> body = new HashMap<>();
        if (format != null) body.put("format", format);
        if (scope != null) body.put("scope", scope);
        if (basePageId != null) body.put("basePageId", basePageId);
        if (pageIds != null) body.put("pageIds", pageIds);
        return body;
    }

    private void saveAttachment(BookPage page, String name, String contentType, byte[] bytes) {
        String extension = name.substring(name.lastIndexOf('.') + 1);
        String key = fileStorage.store(new ByteArrayInputStream(bytes), extension);
        attachmentRepository.save(Attachment.create(page, name, key, contentType, (long) bytes.length));
    }

    private byte[] pngBytes() throws Exception {
        BufferedImage image = new BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }
}
