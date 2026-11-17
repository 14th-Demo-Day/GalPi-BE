package com.galpi.backend.attachment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.galpi.backend.attachment.service.AttachmentPolicy.ValidatedFile;
import com.galpi.backend.global.error.BusinessException;
import com.galpi.backend.global.error.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AttachmentPolicyTest {

    private static final long MB = 1024 * 1024;

    @ParameterizedTest
    @ValueSource(strings = {"a.jpg", "a.jpeg", "a.png", "a.pdf", "a.docx", "a.pptx", "a.xlsx", "a.hwp", "회의록.PDF"})
    void 허용_확장자는_통과한다(String name) {
        assertThat(AttachmentPolicy.validate(name, 1).originalName()).isEqualTo(name);
    }

    @ParameterizedTest
    @ValueSource(strings = {"a.exe", "a.gif", "a.zip", "noextension", "a.", "a.pdf.exe"})
    void 허용하지_않는_확장자는_UNSUPPORTED_FILE_TYPE(String name) {
        assertError(() -> AttachmentPolicy.validate(name, 1), ErrorCode.UNSUPPORTED_FILE_TYPE);
    }

    @Test
    void 확장자로_ContentType을_정한다() {
        ValidatedFile file = AttachmentPolicy.validate("사진.JPG", 1);

        assertThat(file.extension()).isEqualTo("jpg");
        assertThat(file.contentType()).isEqualTo("image/jpeg");
    }

    @Test
    void 경로가_붙은_파일명은_이름만_남긴다() {
        assertThat(AttachmentPolicy.validate("C:\\Users\\me\\회의록.pdf", 1).originalName()).isEqualTo("회의록.pdf");
        assertThat(AttachmentPolicy.validate("/tmp/a/b.png", 1).originalName()).isEqualTo("b.png");
    }

    @Test
    void 정확히_10MB는_되고_넘으면_FILE_TOO_LARGE() {
        AttachmentPolicy.validate("a.pdf", 10 * MB);
        assertError(() -> AttachmentPolicy.validate("a.pdf", 10 * MB + 1), ErrorCode.FILE_TOO_LARGE);
    }

    @Test
    void 빈_파일이나_이름이_없으면_INVALID_INPUT() {
        assertError(() -> AttachmentPolicy.validate("a.pdf", 0), ErrorCode.INVALID_INPUT);
        assertError(() -> AttachmentPolicy.validate("", 1), ErrorCode.INVALID_INPUT);
        assertError(() -> AttachmentPolicy.validate(null, 1), ErrorCode.INVALID_INPUT);
    }

    @Test
    void 속지에_9개까지는_추가되고_10개면_ATTACHMENT_LIMIT_EXCEEDED() {
        AttachmentPolicy.checkCount(9);
        assertError(() -> AttachmentPolicy.checkCount(10), ErrorCode.ATTACHMENT_LIMIT_EXCEEDED);
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(expected);
    }
}
