package com.galpi.backend.page.dto;

import com.galpi.backend.page.entity.PageType;
import jakarta.validation.constraints.NotNull;

/** 1.4.2 속지 추가 */
public record PageCreateRequest(@NotNull(message = "속지 유형을 선택해주세요.") PageType pageType) {
}
