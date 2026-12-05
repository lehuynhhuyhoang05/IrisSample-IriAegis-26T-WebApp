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
            assertThat(me.get("courses").get(0).get("checked_in_active_session").asBoolean()).isTrue();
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

    @Test
    void businessLogicGuardsEnforceEmailUniquenessSessionRevocationStaleCloseAndFutureDates() throws Exception {
        String teacher = login("DEMO-01", demoPassword());
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String subj = "AUD-" + suffix;
        String s1 = "AUD1-" + suffix;
        String s2 = "AUD2-" + suffix;
        String sharedEmail = "audit-" + suffix + "@iriaegis.test";
        UUID openSession = null;
        UUID staleSession = null;

        try {
            // Create temporary subject owned by teacher
            send("POST", "/subjects", Map.of("subject_id", subj, "subject_name", "Môn kiểm thử nghiệp vụ"), teacher, 201);

            // 1. Unique active student email enforced on create and update
            send("POST", "/students", Map.of(
                    "student_id", s1, "full_name", "SV Audit 1", "email", sharedEmail,
                    "checkin_password", "InitPass-26!", "subject_id", subj), teacher, 201);
            JsonNode dupCreate = send("POST", "/students", Map.of(
                    "student_id", s2, "full_name", "SV Audit 2", "email", sharedEmail.toUpperCase(),
                    "checkin_password", "InitPass-26!", "subject_id", subj), teacher, 409);
            assertThat(dupCreate.get("error").get("code").asString()).isEqualTo("EMAIL_EXISTS");

            send("POST", "/students", Map.of(
                    "student_id", s2, "full_name", "SV Audit 2", "subject_id", subj), teacher, 201);
            JsonNode dupUpdate = send("PUT", "/students/" + s2, Map.of("email", sharedEmail), teacher, 409);
            assertThat(dupUpdate.get("error").get("code").asString()).isEqualTo("EMAIL_EXISTS");

            // 2. Teacher resets student password via POST /students/{id}/password -> student logs in; reset revokes old JWT
            send("POST", "/students/" + s2 + "/password", Map.of("new_password", "ResetPass-26!"), teacher, 200);
            String tokenBeforeReset = send("POST", "/student/auth/login",
                    Map.of("student_id", s2, "password", "ResetPass-26!"), null, 200).get("access_token").asString();
            send("GET", "/student/me", null, tokenBeforeReset, 200);

            // Teacher resets again -> revokes tokenBeforeReset
            send("POST", "/students/" + s2 + "/password", Map.of("new_password", "ResetPass2-26!"), teacher, 200);
            send("GET", "/student/me", null, tokenBeforeReset, 401);

            // Student logs in and changes password -> revokes current token
            String tokenAfterReset = send("POST", "/student/auth/login",
                    Map.of("student_id", s2, "password", "ResetPass2-26!"), null, 200).get("access_token").asString();
            send("POST", "/student/change-password",
                    Map.of("current_password", "ResetPass2-26!", "new_password", "SelfPass-26!"), tokenAfterReset, 200);
            send("GET", "/student/me", null, tokenAfterReset, 401);
            String tokenAfterSelf = send("POST", "/student/auth/login",
                    Map.of("student_id", s2, "password", "SelfPass-26!"), null, 200).get("access_token").asString();

            // 3. Far-future manual check-in date rejected (422)
            send("POST", "/attendance", Map.of(
                    "student_id", s1, "subject_id", subj,
                    "uuid", UUID.randomUUID().toString(), "checkin_date", "2099-01-01"), teacher, 422);

            // 4. Stale OPEN class_session from yesterday is hidden from /sessions/active and rejected (410) on QR check-in
            staleSession = UUID.randomUUID();
            db.sql("""
                    INSERT INTO class_session (id, subject_id, session_date, opened_by, opened_at, late_after_at, qr_secret, status)
                    VALUES (:id, :subj, current_date - 2, 'DEMO-01', now() - interval '2 days', now() - interval '2 days', '0123456789abcdef', 'OPEN')
                    """).param("id", staleSession).param("subj", subj).update();
            assertThat(send("GET", "/sessions/active?subject_id=" + subj, null, teacher, 200).get("active").asBoolean()).isFalse();
            var staleQr = multipart("/checkin/qr", null,
                    Map.of("session_id", staleSession.toString(), "qr_code", "123456", "student_id", s1),
                    "file", "q.png", "image/png", samplePng());
            assertThat(staleQr.statusCode()).isEqualTo(410);
            db.sql("DELETE FROM class_session WHERE id = :id").param("id", staleSession).update();
            staleSession = null;

            // 5. Opened class_session with 0 check-ins still counts toward total_sessions, and checked_in_active_session starts false
            JsonNode opened = send("POST", "/sessions", Map.of("subject_id", subj, "late_after_minutes", 15), teacher, 201);
            openSession = UUID.fromString(opened.get("session_id").asString());
            JsonNode summary = send("GET", "/subjects/" + subj + "/attendance-summary", null, teacher, 200);
            assertThat(summary.get("total_sessions").asLong()).isEqualTo(1);
            JsonNode meBefore = send("GET", "/student/me", null, tokenAfterSelf, 200);
            assertThat(meBefore.get("courses").get(0).get("total_sessions").asLong()).isEqualTo(1);
            assertThat(meBefore.get("courses").get(0).get("checked_in_active_session").asBoolean()).isFalse();

            // 6. Soft-deleting the subject automatically closes its OPEN class_session
            send("DELETE", "/subjects/" + subj, null, teacher, 204);
            String dbStatus = db.sql("SELECT status FROM class_session WHERE id = :id")
                    .param("id", openSession).query(String.class).single();
            assertThat(dbStatus).isEqualTo("CLOSED");
        } finally {
            db.sql("DELETE FROM checkin_history WHERE subject_id = :s").param("s", subj).update();
            if (openSession != null) db.sql("DELETE FROM class_session WHERE id = :id").param("id", openSession).update();
            if (staleSession != null) db.sql("DELETE FROM class_session WHERE id = :id").param("id", staleSession).update();
            db.sql("DELETE FROM enrollment WHERE subject_id = :s").param("s", subj).update();
            db.sql("DELETE FROM student_auth_session WHERE student_id IN (:a, :b)").param("a", s1).param("b", s2).update();
            db.sql("DELETE FROM student WHERE student_id IN (:a, :b)").param("a", s1).param("b", s2).update();
            db.sql("DELETE FROM subject WHERE subject_id = :s").param("s", subj).update();
        }
    }

    @Test
    void duplicateFaceEnrollmentAndSameSessionProxyCheckinAreBlocked() throws Exception {
        String teacher = login("DEMO-01", demoPassword());
        String s1 = "DUP1-" + UUID.randomUUID().toString().substring(0, 8);
        String s2 = "DUP2-" + UUID.randomUUID().toString().substring(0, 8);
        byte[] png = samplePng();

        // Simulate same physical person: ID photo (vId) vs webcam (vCam) with cosine ~0.69 (>= 0.65 dup guard)
        float[] vId = new float[192];
        vId[10] = 1.0f;
        float[] vCam = new float[192];
        vCam[10] = 0.69f;
        vCam[11] = (float) Math.sqrt(1.0 - 0.69 * 0.69);

        try {
            send("POST", "/students", Map.of(
                    "student_id", s1, "full_name", "Người Thật 1",
                    "checkin_password", "StudentPass-26T!", "subject_id", "WEB301"), teacher, 201);
            send("POST", "/students", Map.of(
                    "student_id", s2, "full_name", "Hồ Sơ Trùng 2",
                    "checkin_password", "StudentPass-26T!", "subject_id", "WEB301"), teacher, 201);

            // 1. Register vId on s1 -> succeeds
            when(ai.embed(any(), any())).thenReturn(new AiClient.EmbedResult("mobilefacenet-192d-v1", vId));
            assertThat(upload("/students/" + s1 + "/photo", "image/png", png, teacher).statusCode()).isEqualTo(200);

            // 2. Register vCam (same person, cosine 0.69) on s2 via teacher upload -> 409 DUPLICATE_FACE & photo rolled back
            when(ai.embed(any(), any())).thenReturn(new AiClient.EmbedResult("mobilefacenet-192d-v1", vCam));
            var dupTeacher = upload("/students/" + s2 + "/photo", "image/png", png, teacher);
            assertThat(dupTeacher.statusCode()).isEqualTo(409);
            assertThat(json.readTree(dupTeacher.body()).get("error").get("code").asString()).isEqualTo("DUPLICATE_FACE");
            assertThat(send("GET", "/students/" + s2, null, teacher, 200).get("has_face_template").asBoolean()).isFalse();

            // 3. Register vCam on s2 via Student Portal self-enroll -> 409 DUPLICATE_FACE
            String s2Token = send("POST", "/student/auth/login",
                    Map.of("student_id", s2, "password", "StudentPass-26T!"), null, 200).get("access_token").asString();
            when(ai.verifyLivenessAndEmbed(any(), any()))
                    .thenReturn(new AiClient.VerifyProbe(true, 0.95, 0.05, "mobilefacenet-192d-v1", vCam));
            var dupSelf = multipart("/student/face", s2Token, Map.of(), "file", "self.png", "image/png", png);
            assertThat(dupSelf.statusCode()).isEqualTo(409);
            assertThat(json.readTree(dupSelf.body()).get("error").get("code").asString()).isEqualTo("DUPLICATE_FACE");

            // 4. Layer-2 proxy guard: even if s2 has a distinct template, checking in s1 then s2 with same live probe -> 409 PROXY_CHECKIN_DETECTED
            float[] vOther = basisVector(12);
            when(ai.embed(any(), any())).thenReturn(new AiClient.EmbedResult("mobilefacenet-192d-v1", vOther));
            assertThat(upload("/students/" + s2 + "/photo", "image/png", png, teacher).statusCode()).isEqualTo(200);

            // Live probe matches both s1 (via vId) and s2 (via vOther) -> blend 0.78 on both
            float[] vLive = new float[192];
            vLive[10] = 0.78f;
            vLive[12] = (float) Math.sqrt(1.0 - 0.78 * 0.78);
            when(ai.verifyLivenessAndEmbed(any(), any()))
                    .thenReturn(new AiClient.VerifyProbe(true, 0.98, 0.02, "mobilefacenet-192d-v1", vLive));

            String sess1 = send("POST", "/attendance/verify-session",
                    Map.of("student_id", s1, "subject_id", "WEB301"), teacher, 201).get("session_id").asString();
            var c1 = multipart("/attendance/verify", teacher, Map.of("session_id", sess1), "file", "p.png", "image/png", png);
            assertThat(c1.statusCode()).isEqualTo(201);

            // Now try checking in s2 on the same subject/day with the SAME live face (vLive rotated slightly, still > 0.75 with vOther & > 0.72 with vLive)
            float[] vLive2 = new float[192];
            vLive2[10] = 0.62f;
            vLive2[12] = (float) Math.sqrt(1.0 - 0.62 * 0.62); // ~0.784 with vOther, dot with vLive = 0.4836 + 0.49 = 0.9736!
            when(ai.verifyLivenessAndEmbed(any(), any()))
                    .thenReturn(new AiClient.VerifyProbe(true, 0.98, 0.02, "mobilefacenet-192d-v1", vLive2));

            String sess2 = send("POST", "/attendance/verify-session",
                    Map.of("student_id", s2, "subject_id", "WEB301"), teacher, 201).get("session_id").asString();
            var c2 = multipart("/attendance/verify", teacher, Map.of("session_id", sess2), "file", "p2.png", "image/png", png);
            assertThat(c2.statusCode()).isEqualTo(409);
            assertThat(json.readTree(c2.body()).get("error").get("code").asString()).isEqualTo("PROXY_CHECKIN_DETECTED");
        } finally {
            db.sql("DELETE FROM checkin_history WHERE student_id IN (:a, :b)").param("a", s1).param("b", s2).update();
            db.sql("DELETE FROM attendance_verification_session WHERE student_id IN (:a, :b)").param("a", s1).param("b", s2).update();
            db.sql("DELETE FROM enrollment WHERE student_id IN (:a, :b)").param("a", s1).param("b", s2).update();
            db.sql("DELETE FROM student WHERE student_id IN (:a, :b)").param("a", s1).param("b", s2).update();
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
