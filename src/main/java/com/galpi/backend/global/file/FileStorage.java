package com.galpi.backend.global.file;

import java.io.InputStream;
import org.springframework.core.io.Resource;

/**
 * 파일 저장소. 지금은 LocalFileStorage만 있고, 배포 단계에서 S3 구현체로 교체한다.
 *
 * <p>key는 저장소 안에서 파일을 가리키는 값이며 Attachment.fileUrl에 저장된다.
 * (로컬: 업로드 폴더 기준 상대 경로, S3: B와 정한 object key)
 */
public interface FileStorage {

    /**
     * @param content   파일 내용
     * @param extension 저장할 확장자 (점 없이, 소문자)
     * @return 저장된 파일의 key (UUID 기반 이름)
     */
    String store(InputStream content, String extension);

    /** @throws StoredFileNotFoundException 파일이 없으면 */
    Resource load(String key);

    /** 파일이 없으면 아무것도 하지 않는다. */
    void delete(String key);
}
