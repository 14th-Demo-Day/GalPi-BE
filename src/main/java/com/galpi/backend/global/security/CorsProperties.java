package com.galpi.backend.global.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param allowedOrigins 프론트 주소 목록
 */
@ConfigurationProperties("galpi.cors")
public record CorsProperties(List<String> allowedOrigins) {
}
