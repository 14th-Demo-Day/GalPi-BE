package com.galpi.backend.global.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;

class LocalFileStorageTest {

    @TempDir
    Path tempDir;

    private LocalFileStorage storage;

    @BeforeEach
    void setUp() {
        storage = new LocalFileStorage(new FileProperties(tempDir.toString()));
    }

    @Test
    void 저장하면_UUID_이름으로_저장되고_다시_읽을_수_있다() throws Exception {
        String key = storage.store(new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)), "pdf");

        assertThat(key).matches("[0-9a-f\\-]{36}\\.pdf");
        assertThat(Files.readString(tempDir.resolve(key))).isEqualTo("hello");
        Resource resource = storage.load(key);
        assertThat(resource.getContentAsString(StandardCharsets.UTF_8)).isEqualTo("hello");
    }

    @Test
    void 삭제하면_파일이_없어지고_없는_파일을_지워도_괜찮다() {
        String key = storage.store(new ByteArrayInputStream(new byte[]{1}), "png");

        storage.delete(key);
        storage.delete(key);

        assertThat(Files.exists(tempDir.resolve(key))).isFalse();
    }

    @Test
    void 없는_파일을_읽으면_StoredFileNotFoundException() {
        assertThatThrownBy(() -> storage.load("missing.pdf"))
                .isInstanceOf(StoredFileNotFoundException.class);
    }

    @Test
    void 업로드_폴더_밖을_가리키는_key는_거부한다() {
        assertThatThrownBy(() -> storage.load("../secret.txt")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> storage.delete("../../etc/passwd")).isInstanceOf(IllegalArgumentException.class);
    }
}
