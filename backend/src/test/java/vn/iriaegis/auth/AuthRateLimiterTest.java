package vn.iriaegis.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import vn.iriaegis.web.ApiError;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthRateLimiterTest {
    private static final class MutableClock extends Clock {
        private Instant now;
        MutableClock(Instant start) { this.now = start; }
        void advance(Duration delta) { this.now = this.now.plus(delta); }
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @Test
    void blocksAfterLimitAndResetsAfterWindow() {
        var clock = new MutableClock(Instant.parse("2026-11-27T00:00:00Z"));
        var limiter = new AuthRateLimiter(clock, 2, Duration.ofSeconds(60));

        limiter.check("login", "127.0.0.1", "DEMO-01");
        limiter.check("login", "127.0.0.1", "demo-01");
        assertThatThrownBy(() -> limiter.check("login", "127.0.0.1", "DEMO-01"))
                .isInstanceOf(ApiError.class)
                .satisfies(error -> {
                    var api = (ApiError) error;
                    assertThat(api.status()).isEqualTo(429);
                    assertThat(api.code()).isEqualTo("RATE_LIMITED");
                });

        limiter.check("login", "127.0.0.1", "DEMO-02");
        clock.advance(Duration.ofSeconds(61));
        limiter.check("login", "127.0.0.1", "DEMO-01");
    }
}
