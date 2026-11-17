package com.galpi.backend.global.file;

/** DB에는 첨부 기록이 있지만 저장소에 실제 파일이 없을 때 */
public class StoredFileNotFoundException extends RuntimeException {

    public StoredFileNotFoundException(String key) {
        super("저장된 파일을 찾을 수 없습니다: " + key);
    }
}
