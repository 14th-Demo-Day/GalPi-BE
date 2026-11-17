package com.galpi.backend.global.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class JwtProviderTest {

    private static final String SECRET = "test-secret-key-test-secret-key-0123456789";
    private static final Instant NOW = Instant.parse("2026-11-17T00:00:00Z");
    private static final Duration EXPIRATION = Duration.ofHours(24);

    private JwtProvider providerAt(Instant instant, String secret) {
        return new JwtProvider(new JwtProperties(secret, EXPIRATION), Clock.fixed(instant, ZoneOffset.UTC));
    }

    @Test
    void 발급한_토큰에서_userId를_꺼낼_수_있다() {
        JwtProvider provider = providerAt(NOW, SECRET);

        String token = provider.createAccessToken(42L);

        assertThat(provider.parseUserId(token)).contains(42L);
    }

    @Test
    void 만료_직전까지는_유효하고_만료되면_실패한다() {
        String token = providerAt(NOW, SECRET).createAccessToken(1L);

        assertThat(providerAt(NOW.plus(EXPIRATION).minusSeconds(1), SECRET).parseUserId(token)).contains(1L);
        assertThat(providerAt(NOW.plus(EXPIRATION).plusSeconds(1), SECRET).parseUserId(token)).isEmpty();
    }

    @Test
    void 다른_키로_서명한_토큰은_실패한다() {
        String token = providerAt(NOW, "another-secret-key-another-secret-key-0123").createAccessToken(1L);

        assertThat(providerAt(NOW, SECRET).parseUserId(token)).isEmpty();
    }

    @Test
    void 형식이_잘못된_토큰은_실패한다() {
        JwtProvider provider = providerAt(NOW, SECRET);

        assertThat(provider.parseUserId("not-a-jwt")).isEmpty();
        assertThat(provider.parseUserId("")).isEmpty();
    }

    @Test
    void 비밀키가_32바이트보다_짧으면_시작할_수_없다() {
        assertThatThrownBy(() -> providerAt(NOW, "short"))
                .isInstanceOf(IllegalStateException.class);
    }
}
