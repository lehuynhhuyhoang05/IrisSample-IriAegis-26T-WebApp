package vn.iriaegis;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import vn.iriaegis.biometrics.AiClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class ClassroomV2ApiTest extends AbstractApiTest {

    @Test
    void classSessionKiosk1ToNRotatingQrAndStudentPortalWorkEndToEnd() throws Exception {
        String teacher = login("DEMO-01", demoPassword());
        String sA = "V2A-" + UUID.randomUUID().toString().substring(0, 8);
        String sB = "V2B-" + UUID.randomUUID().toString().substring(0, 8);

        float[] vecA = basisVector(0);
        float[] vecB = basisVector(1);
        float[] vecUnknown = basisVector(2);
        byte[] png = samplePng();
        UUID sessionId = null;

        try {
            send("POST", "/students", Map.of(
                    "student_id", sA, "full_name", "Nguyễn Văn A",
                    "checkin_password", "StudentPass-26T!", "subject_id", "WEB301"), teacher, 201);
            send("POST", "/students", Map.of(
                    "student_id", sB, "full_name", "Trần Thị B",
                    "checkin_password", "StudentPass-26T!", "subject_id", "WEB301"), teacher, 201);

            // 1. Student A logs into Student Portal and CANNOT access admin endpoints
            JsonNode studentLogin = send("POST", "/student/auth/login",
                    Map.of("student_id", sA, "password", "StudentPass-26T!"), null, 200);
            String studentToken = studentLogin.get("access_token").asString();
            assertThat(studentLogin.get("student").get("student_id").asString()).isEqualTo(sA);
            send("GET", "/subjects", null, studentToken, 401);
            send("GET", "/students", null, studentToken, 401);

            // 2. Student A self-enrolls face -> locked automatically -> second attempt blocked -> teacher unlocks
            when(ai.verifyLivenessAndEmbed(any(), any()))
                    .thenReturn(new AiClient.VerifyProbe(true, 0.92, 0.08, "mobilefacenet-192d-v1", vecA));
            var enroll1 = multipart("/student/face", studentToken, Map.of(), "file", "self.png", "image/png", png);
            assertThat(enroll1.statusCode()).isEqualTo(200);
            assertThat(json.readTree(enroll1.body()).get("face_locked").asBoolean()).isTrue();

            var enroll2 = multipart("/student/face", studentToken, Map.of(), "file", "self.png", "image/png", png);
            assertThat(enroll2.statusCode()).isEqualTo(403);
            assertThat(json.readTree(enroll2.body()).get("error").get("code").asString()).isEqualTo("FACE_LOCKED");

            send("POST", "/students/" + sA + "/face/unlock", Map.of(), teacher, 200);
            assertThat(send("GET", "/students/" + sA, null, teacher, 200).get("face_locked").asBoolean()).isFalse();

            // Enroll Student B via teacher photo upload
            when(ai.embed(any(), any()))
                    .thenReturn(new AiClient.EmbedResult("mobilefacenet-192d-v1", vecB));
            assertThat(upload("/students/" + sB + "/photo", "image/png", png, teacher).statusCode()).isEqualTo(200);

            // 3. Teacher opens class session and gets live rotating QR code
            JsonNode opened = send("POST", "/sessions", Map.of("subject_id", "WEB301", "late_after_minutes", 15), teacher, 201);
            sessionId = UUID.fromString(opened.get("session_id").asString());
            String qrCode = opened.get("qr_code").asString();
            assertThat(qrCode).matches("\\d{6}");

            // Public session info does NOT leak qr_secret
            JsonNode pub = send("GET", "/checkin/session/" + sessionId, null, null, 200);
            assertThat(pub.get("subject_id").asString()).isEqualTo("WEB301");
            assertThat(pub.has("qr_secret")).isFalse();

            // 4. Kiosk 1:N identifies Student A (201), repeat returns 200 already_checked_in, unknown fails (422)
            when(ai.verifyLivenessAndEmbed(any(), any()))
                    .thenReturn(new AiClient.VerifyProbe(true, 0.90, 0.10, "mobilefacenet-192d-v1", vecA));
            var kiosk1 = multipart("/attendance/identify", teacher,
                    Map.of("subject_id", "WEB301", "class_session_id", sessionId.toString()),
                    "file", "kiosk.png", "image/png", png);
            assertThat(kiosk1.statusCode()).isEqualTo(201);
            JsonNode k1Json = json.readTree(kiosk1.body());
            assertThat(k1Json.get("student_id").asString()).isEqualTo(sA);
            assertThat(k1Json.get("checkin").get("verification_method").asString()).isEqualTo("KIOSK_FACE");

            var kioskRepeat = multipart("/attendance/identify", teacher,
                    Map.of("subject_id", "WEB301", "class_session_id", sessionId.toString()),
                    "file", "kiosk.png", "image/png", png);
            assertThat(kioskRepeat.statusCode()).isEqualTo(200);
            assertThat(json.readTree(kioskRepeat.body()).get("already_checked_in").asBoolean()).isTrue();

            when(ai.verifyLivenessAndEmbed(any(), any()))
                    .thenReturn(new AiClient.VerifyProbe(true, 0.90, 0.10, "mobilefacenet-192d-v1", vecUnknown));
            var kioskUnknown = multipart("/attendance/identify", teacher,
                    Map.of("subject_id", "WEB301"), "file", "u.png", "image/png", png);
            assertThat(kioskUnknown.statusCode()).isEqualTo(422);
            assertThat(json.readTree(kioskUnknown.body()).get("error").get("code").asString()).isEqualTo("FACE_NOT_RECOGNIZED");

            // 5. Rotating QR check-in for Student B: rejects invalid QR (422), accepts live QR (201 QR_FACE)
            when(ai.verifyLivenessAndEmbed(any(), any()))
                    .thenReturn(new AiClient.VerifyProbe(true, 0.91, 0.09, "mobilefacenet-192d-v1", vecB));
            var badQr = multipart("/checkin/qr", null,
                    Map.of("session_id", sessionId.toString(), "qr_code", "999999", "student_id", sB),
                    "file", "qr.png", "image/png", png);
            assertThat(badQr.statusCode()).isEqualTo(422);

            var goodQr = multipart("/checkin/qr", null,
                    Map.of("session_id", sessionId.toString(), "qr_code", qrCode, "student_id", sB),
                    "file", "qr.png", "image/png", png);
            assertThat(goodQr.statusCode()).isEqualTo(201);
            assertThat(json.readTree(goodQr.body()).get("checkin").get("verification_method").asString()).isEqualTo("QR_FACE");

            // 6. Student A sees their attendance in /student/me & /student/attendance
            JsonNode me = send("GET", "/student/me", null, studentToken, 200);
            assertThat(me.get("courses").get(0).get("present_count").asLong()).isGreaterThanOrEqualTo(1);
            JsonNode hist = send("GET", "/student/attendance", null, studentToken, 200);
            assertThat(hist.get("total").asInt()).isGreaterThanOrEqualTo(1);

            // 7. Teacher closes session -> subsequent QR check-in rejected (410 SESSION_CLOSED)
            send("POST", "/sessions/" + sessionId + "/close", Map.of(), teacher, 200);
            var closedQr = multipart("/checkin/qr", null,
                    Map.of("session_id", sessionId.toString(), "qr_code", qrCode, "student_id", sB),
                    "file", "qr.png", "image/png", png);
            assertThat(closedQr.statusCode()).isEqualTo(410);
        } finally {
            db.sql("DELETE FROM checkin_history WHERE student_id IN (:a, :b)").param("a", sA).param("b", sB).update();
            db.sql("DELETE FROM enrollment WHERE student_id IN (:a, :b)").param("a", sA).param("b", sB).update();
            db.sql("DELETE FROM student WHERE student_id IN (:a, :b)").param("a", sA).param("b", sB).update();
            if (sessionId != null) {
                db.sql("DELETE FROM class_session WHERE id = :id").param("id", sessionId).update();
            }
        }
    }

    private HttpResponse<String> multipart(String path, String token, Map<String, String> fields,
                                           String fileField, String fileName, String mime, byte[] bytes) throws Exception {
        String boundary = "v2-" + UUID.randomUUID();
        var body = new ByteArrayOutputStream();
        for (var entry : fields.entrySet()) {
            body.writeBytes(("--" + boundary + "\r\nContent-Disposition: form-data; name=\""
                    + entry.getKey() + "\"\r\n\r\n" + entry.getValue() + "\r\n").getBytes(StandardCharsets.UTF_8));
        }
        body.writeBytes(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + fileField
                + "\"; filename=\"" + fileName + "\"\r\nContent-Type: " + mime + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.writeBytes(bytes);
        body.writeBytes(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        var req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1" + path))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()));
        if (token != null) req.header("Authorization", "Bearer " + token);
        return http.send(req.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static float[] basisVector(int index) {
        float[] v = new float[192];
        v[index] = 1.0f;
        return v;
    }

    private static byte[] samplePng() throws Exception {
        var img = new BufferedImage(80, 80, BufferedImage.TYPE_INT_RGB);
        var out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }
}
