package vn.iriaegis.biometrics;

import vn.iriaegis.web.ApiError;

public final class BiometricMath {
    public static final int DEFAULT_DIMENSIONS = 512;
    public static final int LEGACY_DIMENSIONS = 192;
    public static final int DIMENSIONS = DEFAULT_DIMENSIONS;

    public static final double MATCH_THRESHOLD = 0.40;
    public static final double DUPLICATE_ENROLL_THRESHOLD = 0.42;
    public static final double PROXY_CHECKIN_THRESHOLD = 0.45;
    public static final double IDENTIFY_MARGIN = 0.08;

    public record ModelProfile(
            int dimensions,
            double matchThreshold,
            double duplicateEnrollThreshold,
            double proxyCheckinThreshold,
            double identifyMargin,
            double plattA,
            double plattB) {}

    private static final ModelProfile ARCFACE_512D =
            new ModelProfile(512, 0.40, 0.42, 0.45, 0.08, 27.8417, -11.1367);
    private static final ModelProfile LEGACY_192D =
            new ModelProfile(192, 0.75, 0.65, 0.72, 0.05, 18.0, -13.5);

    private BiometricMath() {}

    public static boolean isSupportedDimension(int dim) {
        return dim == DEFAULT_DIMENSIONS || dim == LEGACY_DIMENSIONS;
    }

    public static ModelProfile profileFor(String modelVersion) {
        if (modelVersion != null && modelVersion.startsWith("mobilefacenet")) {
            return LEGACY_192D;
        }
        return ARCFACE_512D;
    }

    public static double calibratedConfidence(double rawCosine, String modelVersion) {
        ModelProfile profile = profileFor(modelVersion);
        double z = Math.max(-40.0, Math.min(40.0, profile.plattA() * rawCosine + profile.plattB()));
        double prob = 1.0 / (1.0 + Math.exp(-z));
        return Math.round(prob * 10000.0) / 10000.0;
    }

    public static float[] validateAndNormalize(float[] vector) {
        if (vector == null || !isSupportedDimension(vector.length)) {
            throw new ApiError(502, "INVALID_AI_RESPONSE",
                    "Dịch vụ AI trả vector đặc trưng không đúng số chiều hợp lệ (192 hoặc 512).");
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
        float[] normalized = new float[vector.length];
        for (int i = 0; i < vector.length; i++) {
            normalized[i] = (float) (vector[i] / norm);
        }
        return normalized;
    }

    public static double cosineSimilarity(float[] a, float[] b) {
        if (a == null || b == null || a.length != b.length || !isSupportedDimension(a.length)) {
            throw new IllegalArgumentException("Expected two matching supported biometric vectors (192 or 512 dims)");
        }
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < a.length; i++) {
            dot += (double) a[i] * b[i];
            normA += (double) a[i] * a[i];
            normB += (double) b[i] * b[i];
        }
        double denom = Math.sqrt(normA) * Math.sqrt(normB);
        return denom <= 1e-12 ? 0.0 : dot / denom;
    }

    public static String toPostgresRealArray(float[] vector) {
        return formatVector(vector, '{', '}');
    }

    /** Formats a float embedding into a pgvector literal string (`[v0,v1,...]`). */
    public static String toPgVectorLiteral(float[] vector) {
        return formatVector(vector, '[', ']');
    }

    private static String formatVector(float[] vector, char open, char close) {
        var out = new StringBuilder(vector.length * 10 + 2);
        out.append(open);
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) out.append(',');
            out.append(vector[i]);
        }
        out.append(close);
        return out.toString();
    }
}
