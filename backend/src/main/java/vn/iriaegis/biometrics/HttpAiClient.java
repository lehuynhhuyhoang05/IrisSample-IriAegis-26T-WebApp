package vn.iriaegis.biometrics;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.iriaegis.web.ApiError;

@Component
class HttpAiClient implements AiClient {
    private final HttpClient http;
    private final JsonMapper json;
    private final String baseUrl;
    private final Duration timeout;

    HttpAiClient(JsonMapper json,
                 @Value("${iriaegis.ai.base-url:http://127.0.0.1:8000}") String baseUrl,
                 @Value("${iriaegis.ai.timeout-ms:8000}") long timeoutMs) {
        this.json = json;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.timeout = Duration.ofMillis(Math.max(500, timeoutMs));
        this.http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(this.timeout)
                .build();
    }

    @Override
    public EmbedResult embed(byte[] image, MediaType contentType) {
        JsonNode data = postImage("/api/v1/embed?mode=enroll", image, contentType);
        String version = data.path("model_version").asString("");
        float[] vector = readVector(data.get("embedding"));
        if (version.isBlank()) {
            throw new ApiError(502, "INVALID_AI_RESPONSE", "Dịch vụ AI thiếu thông tin phiên bản model.");
        }
        JsonNode quality = data.get("quality");
        Double qualityScore = quality != null && quality.has("quality_score")
                ? quality.get("quality_score").asDouble() : null;
        String qualityMetaJson = quality != null && quality.isObject()
                ? json.writeValueAsString(quality) : null;
        return new EmbedResult(version, BiometricMath.validateAndNormalize(vector), qualityScore, qualityMetaJson);
    }

    @Override
    public VerifyProbe verifyLivenessAndEmbed(byte[] image, MediaType contentType) {
        JsonNode data = postImage("/api/v1/verify-liveness-and-embed?mode=verify", image, contentType);
        JsonNode liveness = data.get("liveness");
        String version = data.path("model_version").asString("");
        if (liveness == null || !liveness.has("is_real") || version.isBlank()) {
            throw new ApiError(502, "INVALID_AI_RESPONSE", "Dịch vụ AI trả phản hồi xác thực không hợp lệ.");
        }
        float[] vector = BiometricMath.validateAndNormalize(readVector(data.get("embedding")));
        return new VerifyProbe(
                liveness.get("is_real").asBoolean(),
                liveness.path("real_score").asDouble(0.0),
                liveness.path("spoof_score").asDouble(0.0),
                version,
                vector);
    }

    private JsonNode postImage(String path, byte[] image, MediaType contentType) {
        String boundary = "iriaegis-" + UUID.randomUUID();
        String filename = MediaType.IMAGE_PNG.equals(contentType) ? "frame.png" : "frame.jpg";
        byte[] prefix = ("--" + boundary
                + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + filename + "\"\r\n"
                + "Content-Type: " + contentType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] suffix = ("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8);
        var multipart = new ByteArrayOutputStream(prefix.length + image.length + suffix.length);
        multipart.writeBytes(prefix);
        multipart.writeBytes(image);
        multipart.writeBytes(suffix);

        var builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(timeout)
                .header("Accept", "application/json")
                .header("Content-Type", "multipart/form-data; boundary=" + boundary);
        String requestId = MDC.get("requestId");
        if (requestId != null && !requestId.isBlank()) builder.header("X-Request-Id", requestId);

        HttpResponse<String> response;
        try {
            response = http.send(
                    builder.POST(HttpRequest.BodyPublishers.ofByteArray(multipart.toByteArray())).build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (IOException failure) {
            throw unavailable();
        }

        JsonNode parsed = response.body() == null || response.body().isBlank() ? null : safeParse(response.body());
        if (response.statusCode() == 422 && parsed != null && parsed.has("error")) {
            JsonNode err = parsed.get("error");
            throw new ApiError(422, err.path("code").asString("BIOMETRIC_INVALID"),
                    err.path("message").asString("Ảnh khuôn mặt chưa hợp lệ."));
        }
        if (response.statusCode() >= 500 || parsed == null) {
            throw unavailable();
        }
        if (response.statusCode() >= 400) {
            throw new ApiError(422, "BIOMETRIC_INVALID", "Không xử lý được ảnh khuôn mặt.");
        }
        return parsed;
    }

    private JsonNode safeParse(String raw) {
        try {
            return json.readTree(raw);
        } catch (Exception ignored) {
            return null;
        }
    }

    private float[] readVector(JsonNode node) {
        if (node == null || !node.isArray() || !BiometricMath.isSupportedDimension(node.size())) {
            throw new ApiError(502, "INVALID_AI_RESPONSE", "Dịch vụ AI trả vector không đúng kích thước.");
        }
        float[] out = new float[node.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = (float) node.get(i).asDouble(Double.NaN);
        }
        return out;
    }

    private static ApiError unavailable() {
        return new ApiError(503, "AI_UNAVAILABLE",
                "Không kết nối được dịch vụ xác thực khuôn mặt. Vui lòng thử lại hoặc dùng ghi nhận thủ công.");
    }
}
