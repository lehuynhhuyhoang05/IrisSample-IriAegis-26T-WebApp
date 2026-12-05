package vn.iriaegis.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import vn.iriaegis.web.ApiError;

@Component
public class AuthRateLimiter {
    private static final int DEFAULT_LIMIT = 30;
    private static final Duration DEFAULT_WINDOW = Duration.ofMinutes(1);
    private static final int EVICT_THRESHOLD = 4_096;

    private final Clock clock;
    private final int maxAttempts;
    private final Duration window;
    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Autowired
    public AuthRateLimiter() {
        this(Clock.systemUTC(), DEFAULT_LIMIT, DEFAULT_WINDOW);
    }

    AuthRateLimiter(Clock clock, int maxAttempts, Duration window) {
        this.clock = clock;
        this.maxAttempts = maxAttempts;
        this.window = window;
    }

    private record Bucket(Instant resetAt, int count) {}

    public void check(String scope, String clientIp, String identifier) {
        Instant now = clock.instant();
        if (buckets.size() > EVICT_THRESHOLD) {
            buckets.entrySet().removeIf(entry -> !entry.getValue().resetAt().isAfter(now));
        }
        String ip = clientIp == null || clientIp.isBlank() ? "unknown" : clientIp.strip();
        String id = identifier == null ? "" : identifier.strip().toLowerCase(Locale.ROOT);
        String key = scope + ":" + ip + ":" + id;
        Bucket updated = buckets.compute(key, (k, existing) -> {
            if (existing == null || !existing.resetAt().isAfter(now)) {
                return new Bucket(now.plus(window), 1);
            }
            return new Bucket(existing.resetAt(), existing.count() + 1);
        });
        if (updated.count() > maxAttempts) {
            throw new ApiError(429, "RATE_LIMITED", "Quá nhiều yêu cầu xác thực. Vui lòng thử lại sau ít phút.");
        }
    }
}
