package vn.iriaegis;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Map;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import vn.iriaegis.biometrics.AiClient;
import vn.iriaegis.biometrics.BiometricMath;
import vn.iriaegis.web.ApiError;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class BiometricApiTest extends AbstractApiTest {
    private static float[] basisVector(int primaryIndex, float mixSecond) {
        float[] vec = new float[BiometricMath.DIMENSIONS];
        vec[primaryIndex] = 1.0f;
        vec[(primaryIndex + 1) % BiometricMath.DIMENSIONS] = mixSecond;
        return BiometricMath.validateAndNormalize(vec);
    }

    @Test
    void biometricVerificationBindsSingleUseSessionChecksLivenessAndMatches1To1() throws Exception {
        String password = demoPassword();
        String teacher = login("DEMO-01", password);
        String other = login("DEMO-02", password);
        String student = "IT-BIO-" + UUID.randomUUID();
        var img = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        var png = new ByteArrayOutputStream();
        ImageIO.write(img, "png", png);
        byte[] pngBytes = png.toByteArray();

        float[] enrolledVec = basisVector(0, 0.1f);
        float[] samePersonProbe = basisVector(0, 0.12f);
        float[] impostorProbe = basisVector(10, 0.0f);

        try {
            send("POST", "/students", Map.of("student_id", student, "full_name", "Sinh viên Sinh trắc", "subject_id", "WEB301"), teacher, 201);

            // Cannot start session before face template exists
            send("POST", "/attendance/verify-session",
                    Map.of("student_id", student, "subject_id", "WEB301", "checkin_date", "2026-11-27"), teacher, 422);

            // Upload portrait -> enrolls 512-d face template
            when(ai.embed(any(), any())).thenReturn(new AiClient.EmbedResult("arcface-w600k-mbf-512d", enrolledVec));
            var uploaded = upload("/students/" + student + "/photo", "image/png", pngBytes, teacher);
            assertThat(uploaded.statusCode()).isEqualTo(200);
            assertThat(json.readTree(uploaded.body()).get("face_enrolled").asBoolean()).isTrue();
            assertThat(send("GET", "/students/" + student, null, teacher, 200).get("has_face_template").asBoolean()).isTrue();

            // Other teacher forbidden from starting session
            send("POST", "/attendance/verify-session",
                    Map.of("student_id", student, "subject_id", "WEB301", "checkin_date", "2026-11-27"), other, 403);

            // Attempt 1: Spoof / FAKE rejected AND consumes session permanently
            UUID spoofSession = UUID.fromString(send("POST", "/attendance/verify-session",
                    Map.of("student_id", student, "subject_id", "WEB301", "checkin_date", "2026-11-27"), teacher, 201)
                    .get("session_id").asString());
            when(ai.verifyLivenessAndEmbed(any(), any())).thenReturn(
                    new AiClient.VerifyProbe(false, 0.02, 0.98, "arcface-w600k-mbf-512d", samePersonProbe));
            var spoofRes = upload("/attendance/verify?session_id=" + spoofSession, "image/png", pngBytes, teacher);
            assertThat(spoofRes.statusCode()).isEqualTo(422);
            assertThat(json.readTree(spoofRes.body()).get("error").get("code").asString()).isEqualTo("LIVENESS_FAILED");
            // Reusing consumed spoofSession returns 409
            assertThat(upload("/attendance/verify?session_id=" + spoofSession, "image/png", pngBytes, teacher).statusCode()).isEqualTo(409);

            // Attempt 2: Real liveness, WRONG person -> 422 FACE_MISMATCH & no check-in created
            UUID mismatchSession = UUID.fromString(send("POST", "/attendance/verify-session",
                    Map.of("student_id", student, "subject_id", "WEB301", "checkin_date", "2026-11-27"), teacher, 201)
                    .get("session_id").asString());
            when(ai.verifyLivenessAndEmbed(any(), any())).thenReturn(
                    new AiClient.VerifyProbe(true, 0.99, 0.01, "arcface-w600k-mbf-512d", impostorProbe));
            var mismatchRes = upload("/attendance/verify?session_id=" + mismatchSession, "image/png", pngBytes, teacher);
            assertThat(mismatchRes.statusCode()).isEqualTo(422);
            assertThat(json.readTree(mismatchRes.body()).get("error").get("code").asString()).isEqualTo("FACE_MISMATCH");
            assertThat(send("GET", "/attendance?subject_id=WEB301&date=2026-11-27", null, teacher, 200).get("total").asInt()).isZero();

            // Attempt 3: Real liveness + matching student -> 201 Created, single-use enforced
            UUID validSession = UUID.fromString(send("POST", "/attendance/verify-session",
                    Map.of("student_id", student, "subject_id", "WEB301", "checkin_date", "2026-11-27"), teacher, 201)
                    .get("session_id").asString());
            when(ai.verifyLivenessAndEmbed(any(), any())).thenReturn(
                    new AiClient.VerifyProbe(true, 0.994, 0.006, "arcface-w600k-mbf-512d", samePersonProbe));
            var verifiedRes = upload("/attendance/verify?session_id=" + validSession, "image/png", pngBytes, teacher);
            assertThat(verifiedRes.statusCode()).isEqualTo(201);
            JsonNode verified = json.readTree(verifiedRes.body());
            assertThat(verified.get("checkin").get("verification_method").asString()).isEqualTo("FACE_LIVENESS");
            assertThat(verified.get("face_similarity").asDouble()).isGreaterThan(0.99);
            assertThat(verified.get("face_confidence").asDouble()).isGreaterThan(0.95);

            // Replay of validSession is blocked (409) & starting another session on same day is blocked (409)
            assertThat(upload("/attendance/verify?session_id=" + validSession, "image/png", pngBytes, teacher).statusCode()).isEqualTo(409);
            send("POST", "/attendance/verify-session",
                    Map.of("student_id", student, "subject_id", "WEB301", "checkin_date", "2026-11-27"), teacher, 409);

            // Replacing photo with non-face image clears stale template
            when(ai.embed(any(), any())).thenThrow(new ApiError(422, "NO_FACE", "Không có khuôn mặt."));
            var nonFace = upload("/students/" + student + "/photo", "image/png", pngBytes, teacher);
            assertThat(nonFace.statusCode()).isEqualTo(200);
            assertThat(json.readTree(nonFace.body()).get("face_enrolled").asBoolean()).isFalse();
            assertThat(send("GET", "/students/" + student, null, teacher, 200).get("has_face_template").asBoolean()).isFalse();
        } finally {
            db.sql("DELETE FROM checkin_history WHERE student_id = :id").param("id", student).update();
            db.sql("DELETE FROM attendance_verification_session WHERE student_id = :id").param("id", student).update();
            db.sql("DELETE FROM enrollment WHERE student_id = :id").param("id", student).update();
            db.sql("DELETE FROM student WHERE student_id = :id").param("id", student).update();
            send("POST", "/auth/logout", Map.of(), teacher, 200);
            send("POST", "/auth/logout", Map.of(), other, 200);
        }
    }

    @Test
    void signedFlashOrderChallengeBlocksTamperingMismatchAndReplay() throws Exception {
        String password = demoPassword();
        String teacher = login("DEMO-01", password);
        String student = "IT-CHL-" + UUID.randomUUID();
        var img = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        var png = new ByteArrayOutputStream();
        ImageIO.write(img, "png", png);
        byte[] pngBytes = png.toByteArray();

        float[] vec = basisVector(2, 0.0f);
        UUID challengeId = null;
        try {
            send("POST", "/students", Map.of("student_id", student, "full_name", "SV Challenge", "subject_id", "WEB301"), teacher, 201);
            when(ai.embed(any(), any())).thenReturn(new AiClient.EmbedResult("arcface-w600k-mbf-512d", vec));
            assertThat(upload("/students/" + student + "/photo", "image/png", pngBytes, teacher).statusCode()).isEqualTo(200);

            JsonNode challenge = send("POST", "/liveness/challenge", Map.of(), null, 201);
            challengeId = UUID.fromString(challenge.get("challenge_id").asString());
            String flashOrder = challenge.get("flash_order").asString();
            String signature = challenge.get("signature").asString();
            assertThat(flashOrder).isIn("RB", "BR");
            assertThat(signature).isNotBlank();
            String wrongOrder = "RB".equals(flashOrder) ? "BR" : "RB";

            UUID session1 = UUID.fromString(send("POST", "/attendance/verify-session",
                    Map.of("student_id", student, "subject_id", "WEB301", "checkin_date", "2026-11-28"), teacher, 201)
                    .get("session_id").asString());

            // 1. Mismatched observed_order -> 422 LIVENESS_CHALLENGE_MISMATCH
            var mismatch = uploadWithFields("/attendance/verify?session_id=" + session1, "image/png", pngBytes, teacher, Map.of(
                    "liveness_challenge_id", challengeId.toString(),
                    "liveness_flash_order", flashOrder,
                    "liveness_signature", signature,
                    "liveness_observed_order", wrongOrder));
            assertThat(mismatch.statusCode()).isEqualTo(422);
            assertThat(json.readTree(mismatch.body()).get("error").get("code").asString())
                    .isEqualTo("LIVENESS_CHALLENGE_MISMATCH");

            // 2. Tampered signature -> 422 LIVENESS_CHALLENGE_INVALID
            var tampered = uploadWithFields("/attendance/verify?session_id=" + session1, "image/png", pngBytes, teacher, Map.of(
                    "liveness_challenge_id", challengeId.toString(),
                    "liveness_flash_order", flashOrder,
                    "liveness_signature", "tampered-sig",
                    "liveness_observed_order", flashOrder));
            assertThat(tampered.statusCode()).isEqualTo(422);
            assertThat(json.readTree(tampered.body()).get("error").get("code").asString())
                    .isEqualTo("LIVENESS_CHALLENGE_INVALID");

            // 3. Valid proof consumes challenge & completes verification -> 201 Created
            when(ai.verifyLivenessAndEmbed(any(), any())).thenReturn(
                    new AiClient.VerifyProbe(true, 0.99, 0.01, "arcface-w600k-mbf-512d", vec));
            var valid = uploadWithFields("/attendance/verify?session_id=" + session1, "image/png", pngBytes, teacher, Map.of(
                    "liveness_challenge_id", challengeId.toString(),
                    "liveness_flash_order", flashOrder,
                    "liveness_signature", signature,
                    "liveness_observed_order", flashOrder));
            assertThat(valid.statusCode()).isEqualTo(201);

            // 4. Replaying the same consumed challenge_id -> 409 LIVENESS_CHALLENGE_REPLAYED
            var replay = uploadWithFields("/attendance/verify?session_id=" + session1, "image/png", pngBytes, teacher, Map.of(
                    "liveness_challenge_id", challengeId.toString(),
                    "liveness_flash_order", flashOrder,
                    "liveness_signature", signature,
                    "liveness_observed_order", flashOrder));
            assertThat(replay.statusCode()).isEqualTo(409);
            assertThat(json.readTree(replay.body()).get("error").get("code").asString())
                    .isEqualTo("LIVENESS_CHALLENGE_REPLAYED");
        } finally {
            if (challengeId != null) {
                db.sql("DELETE FROM liveness_flash_challenge WHERE challenge_id = :id").param("id", challengeId).update();
            }
            db.sql("DELETE FROM checkin_history WHERE student_id = :id").param("id", student).update();
            db.sql("DELETE FROM attendance_verification_session WHERE student_id = :id").param("id", student).update();
            db.sql("DELETE FROM enrollment WHERE student_id = :id").param("id", student).update();
            db.sql("DELETE FROM student WHERE student_id = :id").param("id", student).update();
            send("POST", "/auth/logout", Map.of(), teacher, 200);
        }
    }

    @Test
    void pgvectorHnswIdentifiesTop1GuardsAmbiguousMarginAndBlocksDuplicateEnrollment() throws Exception {
        String password = demoPassword();
        String teacher = login("DEMO-01", password);
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String s1 = "IT-HNSW1-" + suffix;
        String s2 = "IT-HNSW2-" + suffix;
        String s3 = "IT-HNSW3-" + suffix;
        var img = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        var png = new ByteArrayOutputStream();
        ImageIO.write(img, "png", png);
        byte[] pngBytes = png.toByteArray();

        float[] vec1 = basisVector(60, 0.0f);
        float[] vec2 = basisVector(62, 0.0f);
        float[] probeAmbiguous = new float[BiometricMath.DIMENSIONS];
        probeAmbiguous[60] = 0.71f;
        probeAmbiguous[62] = 0.70f;
        probeAmbiguous = BiometricMath.validateAndNormalize(probeAmbiguous);

        try {
            send("POST", "/students", Map.of("student_id", s1, "full_name", "SV HNSW 1", "subject_id", "WEB301"), teacher, 201);
            send("POST", "/students", Map.of("student_id", s2, "full_name", "SV HNSW 2", "subject_id", "WEB301"), teacher, 201);
            send("POST", "/students", Map.of("student_id", s3, "full_name", "SV HNSW Dup", "subject_id", "WEB301"), teacher, 201);

            when(ai.embed(any(), any())).thenReturn(new AiClient.EmbedResult("arcface-w600k-mbf-512d", vec1));
            assertThat(upload("/students/" + s1 + "/photo", "image/png", pngBytes, teacher).statusCode()).isEqualTo(200);

            when(ai.embed(any(), any())).thenReturn(new AiClient.EmbedResult("arcface-w600k-mbf-512d", vec2));
            assertThat(upload("/students/" + s2 + "/photo", "image/png", pngBytes, teacher).statusCode()).isEqualTo(200);

            // Duplicate face guard via pgvector HNSW -> 409 DUPLICATE_FACE
            when(ai.embed(any(), any())).thenReturn(new AiClient.EmbedResult("arcface-w600k-mbf-512d", basisVector(60, 0.05f)));
            var dupRes = upload("/students/" + s3 + "/photo", "image/png", pngBytes, teacher);
            assertThat(dupRes.statusCode()).isEqualTo(409);
            assertThat(json.readTree(dupRes.body()).get("error").get("code").asString()).isEqualTo("DUPLICATE_FACE");

            // Kiosk 1:N HNSW identifies top-1 clearly matching s1
            when(ai.verifyLivenessAndEmbed(any(), any())).thenReturn(
                    new AiClient.VerifyProbe(true, 0.99, 0.01, "arcface-w600k-mbf-512d", basisVector(60, 0.05f)));
            var identifyOk = upload("/attendance/identify?subject_id=WEB301", "image/png", pngBytes, teacher);
            assertThat(identifyOk.statusCode()).isEqualTo(201);
            JsonNode idBody = json.readTree(identifyOk.body());
            assertThat(idBody.get("student_id").asString()).isEqualTo(s1);
            assertThat(idBody.get("face_similarity").asDouble()).isGreaterThan(0.99);

            // Kiosk 1:N HNSW rejects ambiguous top-1 vs top-2 within identifyMargin -> 422 AMBIGUOUS_MATCH
            when(ai.verifyLivenessAndEmbed(any(), any())).thenReturn(
                    new AiClient.VerifyProbe(true, 0.99, 0.01, "arcface-w600k-mbf-512d", probeAmbiguous));
            var identifyAmb = upload("/attendance/identify?subject_id=WEB301", "image/png", pngBytes, teacher);
            assertThat(identifyAmb.statusCode()).isEqualTo(422);
            assertThat(json.readTree(identifyAmb.body()).get("error").get("code").asString()).isEqualTo("AMBIGUOUS_MATCH");
        } finally {
            for (String s : new String[]{s1, s2, s3}) {
                db.sql("DELETE FROM checkin_history WHERE student_id = :id").param("id", s).update();
                db.sql("DELETE FROM attendance_verification_session WHERE student_id = :id").param("id", s).update();
                db.sql("DELETE FROM enrollment WHERE student_id = :id").param("id", s).update();
                db.sql("DELETE FROM student WHERE student_id = :id").param("id", s).update();
            }
            send("POST", "/auth/logout", Map.of(), teacher, 200);
        }
    }
}
