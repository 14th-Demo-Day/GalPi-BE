package com.galpi.backend.global.file;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param uploadDir 로컬 저장 폴더 (.gitignore에 포함)
 */
@ConfigurationProperties("galpi.file")
public record FileProperties(String uploadDir) {
}
