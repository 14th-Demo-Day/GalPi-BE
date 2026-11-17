package com.galpi.backend.global.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param secret                HMAC 서명 키. 32바이트 이상
 * @param accessTokenExpiration Access Token 유효 기간
 */
@ConfigurationProperties("galpi.jwt")
public record JwtProperties(String secret, Duration accessTokenExpiration) {
}
