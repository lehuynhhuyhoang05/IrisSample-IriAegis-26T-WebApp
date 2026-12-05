package vn.iriaegis.biometrics;

import org.springframework.http.MediaType;

public interface AiClient {
    record EmbedResult(String modelVersion, float[] embedding, Double qualityScore, String qualityMetaJson) {
        public EmbedResult(String modelVersion, float[] embedding) {
            this(modelVersion, embedding, null, null);
        }
    }

    record VerifyProbe(boolean isReal, double realScore, double spoofScore, String modelVersion, float[] embedding) {}

    EmbedResult embed(byte[] image, MediaType contentType);

    VerifyProbe verifyLivenessAndEmbed(byte[] image, MediaType contentType);
}
