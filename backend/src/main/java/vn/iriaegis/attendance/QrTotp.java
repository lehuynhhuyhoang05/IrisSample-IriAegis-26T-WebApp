package vn.iriaegis.attendance;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Stateless rotating 6-digit HMAC-SHA256 code (20-second step, +-1 window tolerance)
 * used to prevent students from forwarding static QR screenshots.
 */
public final class QrTotp {
    public static final int WINDOW_SECONDS = 20;
    private static final SecureRandom RANDOM = new SecureRandom();

    private QrTotp() {}

    public static String newSecretHex() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    public static String codeFor(String secretHex, long epochSeconds) {
        return codeForStep(secretHex, Math.floorDiv(epochSeconds, WINDOW_SECONDS));
    }

    public static int secondsRemaining(long epochSeconds) {
        int rem = WINDOW_SECONDS - (int) Math.floorMod(epochSeconds, WINDOW_SECONDS);
        return rem <= 0 ? WINDOW_SECONDS : rem;
    }

    public static boolean verify(String secretHex, String candidate, long epochSeconds) {
        if (secretHex == null || candidate == null) return false;
        String clean = candidate.strip();
        if (clean.length() != 6) return false;
        byte[] given = clean.getBytes(StandardCharsets.US_ASCII);
        long step = Math.floorDiv(epochSeconds, WINDOW_SECONDS);
        for (long offset = -1; offset <= 1; offset++) {
            byte[] expected = codeForStep(secretHex, step + offset).getBytes(StandardCharsets.US_ASCII);
            if (MessageDigest.isEqual(expected, given)) return true;
        }
        return false;
    }

    private static String codeForStep(String secretHex, long step) {
        try {
            byte[] key = HexFormat.of().parseHex(secretHex);
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            byte[] digest = mac.doFinal(ByteBuffer.allocate(8).putLong(step).array());
            int offset = digest[digest.length - 1] & 0x0f;
            int binary = ((digest[offset] & 0x7f) << 24)
                    | ((digest[offset + 1] & 0xff) << 16)
                    | ((digest[offset + 2] & 0xff) << 8)
                    | (digest[offset + 3] & 0xff);
            return String.format("%06d", binary % 1_000_000);
        } catch (GeneralSecurityException | IllegalArgumentException failure) {
            throw new IllegalStateException("Failed to compute QR TOTP", failure);
        }
    }
}
