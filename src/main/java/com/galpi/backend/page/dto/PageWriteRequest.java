package com.galpi.backend.page.dto;

import jakarta.validation.constraints.NotNull;
import java.util.Map;

/**
 * 1.3.6 작성 완료. content에는 이 속지 유형의 항목만 담는다.
 * 보내지 않은 항목은 비워진다(null). 빈 문자열·null 허용.
 */
public record PageWriteRequest(@NotNull(message = "content는 필수입니다.") Map<String, String> content) {
}
