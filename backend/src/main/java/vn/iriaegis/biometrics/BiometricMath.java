package vn.iriaegis.biometrics;

import vn.iriaegis.web.ApiError;

public final class BiometricMath {
    public static final int DIMENSIONS = 192;
    public static final double MATCH_THRESHOLD = 0.75;
    /** Stricter threshold for 1:N enrollment deduplication (catches ID-card vs webcam of same person). */
    public static final double DUPLICATE_ENROLL_THRESHOLD = 0.65;
    /** Threshold for blocking the same physical face checking in for 2 students in the same class/day. */
    public static final double PROXY_CHECKIN_THRESHOLD = 0.72;

    private BiometricMath() {}

    public static float[] validateAndNormalize(float[] vector) {
        if (vector == null || vector.length != DIMENSIONS) {
            throw new ApiError(502, "INVALID_AI_RESPONSE", "Dịch vụ AI trả vector đặc trưng không đúng 192 chiều.");
        }
        double sumSquares = 0.0;
        for (float v : vector) {
            if (!Float.isFinite(v)) {
                throw new ApiError(502, "INVALID_AI_RESPONSE", "Vector đặc trưng chứa giá trị không hợp lệ.");
            }
            sumSquares += (double) v * v;
        }
        double norm = Math.sqrt(sumSquares);
        if (norm <= 1e-12) {
            throw new ApiError(502, "INVALID_AI_RESPONSE", "Vector đặc trưng có độ dài bằng 0.");
        }
        float[] normalized = new float[DIMENSIONS];
        for (int i = 0; i < DIMENSIONS; i++) {
            normalized[i] = (float) (vector[i] / norm);
        }
        return normalized;
    }

    public static double cosineSimilarity(float[] a, float[] b) {
        if (a == null || b == null || a.length != DIMENSIONS || b.length != DIMENSIONS) {
            throw new IllegalArgumentException("Expected two 192-d vectors");
        }
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < DIMENSIONS; i++) {
            dot += (double) a[i] * b[i];
            normA += (double) a[i] * a[i];
            normB += (double) b[i] * b[i];
        }
        double denom = Math.sqrt(normA) * Math.sqrt(normB);
        return denom <= 1e-12 ? 0.0 : dot / denom;
    }

    public static String toPostgresRealArray(float[] vector) {
        var out = new StringBuilder(vector.length * 10 + 2);
        out.append('{');
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) out.append(',');
            out.append(vector[i]);
        }
        out.append('}');
        return out.toString();
    }
}
