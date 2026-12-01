package vn.iriaegis.biometrics;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iriaegis.auth.AuthRateLimiter;
import vn.iriaegis.web.ApiError;

/**
 * Issues single-use, HMAC-SHA256-signed flash-order challenges (RB or BR) and verifies
 * challenge consumption on biometric endpoints to block replay and static pre-recorded spoofs.
 */
@Service
public class LivenessChallengeService {
    static final Duration CHALLENGE_TTL = Duration.ofSeconds(90);
    private static final SecureRandom RNG = new SecureRandom();

    private final JdbcClient db;
    private final SecretKey signingKey;
    private final AuthRateLimiter rateLimiter;
    private final boolean requireChallenge;

    public record IssuedChallenge(UUID challengeId, String flashOrder, OffsetDateTime expiresAt, String signature) {}

    private record StoredChallenge(String flashOrder, OffsetDateTime expiresAt, OffsetDateTime consumedAt) {}

    public LivenessChallengeService(JdbcClient db, SecretKey signingKey, AuthRateLimiter rateLimiter) {
        this(db, signingKey, rateLimiter, false);
    }

    @Autowired
    public LivenessChallengeService(
            JdbcClient db,
            SecretKey signingKey,
            AuthRateLimiter rateLimiter,
            @Value("${iriaegis.biometrics.require-liveness-challenge:false}") boolean requireChallenge) {
        this.db = db;
        this.signingKey = signingKey;
        this.rateLimiter = rateLimiter;
        this.requireChallenge = requireChallenge;
    }

    @Transactional
    public IssuedChallenge issue(String clientIp) {
        rateLimiter.check("liveness-challenge", clientIp, "issue");
        db.sql("DELETE FROM liveness_flash_challenge WHERE expires_at < now() - interval '1 hour'").update();

        UUID id = UUID.randomUUID();
        String order = RNG.nextBoolean() ? "RB" : "BR";
        OffsetDateTime expiresAt = OffsetDateTime.now(ZoneOffset.UTC).plus(CHALLENGE_TTL);
        db.sql("""
                INSERT INTO liveness_flash_challenge (challenge_id, flash_order, issued_ip, expires_at)
                VALUES (:id, :order, :ip, :expires)
                """).param("id", id).param("order", order).param("ip", clientIp).param("expires", expiresAt).update();

        return new IssuedChallenge(id, order, expiresAt, sign(id, order, expiresAt));
    }

    /**
     * Validates and atomically consumes a challenge proof when challengeId is present.
     * Returns false when legacy clients omit challengeId unless require-liveness-challenge is enabled;
     * throws ApiError if challenge proof is required, invalid, or replayed.
     */
    @Transactional
    public boolean verifyAndConsume(UUID challengeId, String flashOrder, String signature, String observedOrder) {
        if (challengeId == null) {
            if (requireChallenge) {
                throw new ApiError(422, "LIVENESS_CHALLENGE_REQUIRED",
                        "Hệ thống yêu cầu xác thực thử thách ánh sáng từ server trước khi nhận diện.");
            }
            return false;
        }
        String normalizedOrder = normalizeOrder(flashOrder);
        String normalizedObserved = normalizeOrder(observedOrder);
        if (normalizedOrder == null || normalizedObserved == null) {
            throw new ApiError(422, "LIVENESS_CHALLENGE_INVALID",
                    "Thiếu thứ tự phản xạ ánh sáng hợp lệ cho phiên kiểm tra liveness.");
        }
        if (!normalizedOrder.equals(normalizedObserved)) {
            throw new ApiError(422, "LIVENESS_CHALLENGE_MISMATCH",
                    "Thứ tự ánh sáng phản xạ không khớp với yêu cầu bảo mật từ server.");
        }
        if (signature == null || signature.isBlank()) {
            throw new ApiError(422, "LIVENESS_CHALLENGE_INVALID",
                    "Thiếu chữ ký xác thực phiên kiểm tra ánh sáng.");
        }

        Optional<StoredChallenge> found = db.sql("""
                SELECT flash_order, expires_at, consumed_at
                FROM liveness_flash_challenge
                WHERE challenge_id = :id
                FOR UPDATE
                """).param("id", challengeId)
                .query((row, idx) -> new StoredChallenge(
                        row.getString("flash_order"),
                        row.getObject("expires_at", OffsetDateTime.class),
                        row.getObject("consumed_at", OffsetDateTime.class)))
                .optional();

        StoredChallenge stored = found.orElseThrow(() -> new ApiError(422, "LIVENESS_CHALLENGE_INVALID",
                "Phiên kiểm tra ánh sáng không tồn tại."));

        if (!stored.flashOrder().equals(normalizedOrder)
                || !constantTimeEquals(sign(challengeId, stored.flashOrder(), stored.expiresAt()), signature.strip())) {
            throw new ApiError(422, "LIVENESS_CHALLENGE_INVALID",
                    "Chữ ký hoặc thứ tự ánh sáng không hợp lệ.");
        }
        if (stored.consumedAt() != null) {
            throw new ApiError(409, "LIVENESS_CHALLENGE_REPLAYED",
                    "Phiên kiểm tra ánh sáng này đã được sử dụng. Hãy thực hiện lại thử thách mới.");
        }
        if (stored.expiresAt().isBefore(OffsetDateTime.now(ZoneOffset.UTC))) {
            throw new ApiError(422, "LIVENESS_CHALLENGE_EXPIRED",
                    "Phiên kiểm tra ánh sáng đã hết hạn. Hãy thực hiện lại.");
        }

        int updated = db.sql("""
                UPDATE liveness_flash_challenge
                SET consumed_at = now()
                WHERE challenge_id = :id AND consumed_at IS NULL AND expires_at > now()
                """).param("id", challengeId).update();
        if (updated == 0) {
            throw new ApiError(409, "LIVENESS_CHALLENGE_REPLAYED",
                    "Phiên kiểm tra ánh sáng này đã được sử dụng. Hãy thực hiện lại thử thách mới.");
        }
        return true;
    }

    private String sign(UUID id, String order, OffsetDateTime expiresAt) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(signingKey);
            String payload = id + ":" + order + ":" + expiresAt.toEpochSecond();
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException | InvalidKeyException error) {
            throw new IllegalStateException("Cannot compute HMAC-SHA256 signature for liveness challenge", error);
        }
    }

    private static String normalizeOrder(String order) {
        if (order == null) return null;
        String up = order.strip().toUpperCase();
        return ("RB".equals(up) || "BR".equals(up)) ? up : null;
    }

    private static boolean constantTimeEquals(String expected, String provided) {
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8));
    }
}
