package vn.iriaegis.biometrics;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.json.JsonMapper;
import vn.iriaegis.attendance.Attendance;
import vn.iriaegis.auth.Account;
import vn.iriaegis.catalog.Subjects;
import vn.iriaegis.enrollment.PhotoNormalizer;
import vn.iriaegis.web.ApiError;

@Service
public class BiometricVerification {
    static final Duration SESSION_TTL = Duration.ofSeconds(90);
    private static final ZoneId LOCAL_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final JdbcClient db;
    private final TransactionTemplate tx;
    private final Subjects subjects;
    private final Attendance attendance;
    private final AiClient ai;
    private final JsonMapper json;

    BiometricVerification(JdbcClient db, TransactionTemplate tx, Subjects subjects,
                          Attendance attendance, AiClient ai, JsonMapper json) {
        this.db = db;
        this.tx = tx;
        this.subjects = subjects;
        this.attendance = attendance;
        this.ai = ai;
        this.json = json;
    }

    public record EnrollmentResult(boolean faceEnrolled, String modelVersion, String warning) {}
    public record StoredTemplate(String studentId, String modelVersion, float[] embedding) {}
    public record SessionIssued(UUID sessionId, String studentId, String subjectId, LocalDate checkinDate,
                                OffsetDateTime expiresAt, String modelVersion) {}
    public record VerifiedCheckin(Attendance.Receipt checkin, boolean created, double livenessScore,
                                  double faceSimilarity, String modelVersion) {}
    private record ClaimedSession(UUID id, String studentId, String subjectId, LocalDate checkinDate,
                                  String issuedBy, OffsetDateTime expiresAt, OffsetDateTime consumedAt) {}

    public EnrollmentResult syncPhotoTemplate(String studentId, byte[] normalizedBytes, MediaType contentType) {
        db.sql("DELETE FROM student_face_embedding WHERE student_id = :id").param("id", studentId).update();
        try {
            AiClient.EmbedResult embedded = ai.embed(normalizedBytes, contentType);
            if (embedded == null) {
                return new EnrollmentResult(false, null, "Dịch vụ AI chưa phản hồi mẫu khuôn mặt.");
            }
            String pgArray = BiometricMath.toPostgresRealArray(embedded.embedding());
            db.sql("""
                    INSERT INTO student_face_embedding (student_id, model_version, embedding, updated_at)
                    VALUES (:id, :version, :embedding::real[], now())
                    ON CONFLICT (student_id) DO UPDATE
                        SET model_version = excluded.model_version, embedding = excluded.embedding, updated_at = now()
                    """).param("id", studentId).param("version", embedded.modelVersion())
                    .param("embedding", pgArray).update();
            return new EnrollmentResult(true, embedded.modelVersion(), null);
        } catch (ApiError failure) {
            return new EnrollmentResult(false, null, failure.getMessage());
        }
    }

    public Optional<StoredTemplate> findTemplate(String studentId) {
        return db.sql("""
                SELECT student_id, model_version, array_to_json(embedding)::text AS embedding_json
                FROM student_face_embedding WHERE student_id = :id
                """).param("id", studentId).query((row, index) -> new StoredTemplate(
                row.getString("student_id"),
                row.getString("model_version"),
                json.readValue(row.getString("embedding_json"), float[].class))).optional();
    }

    public SessionIssued startSession(Account actor, String studentId, String subjectId, LocalDate checkinDate) {
        if (studentId == null || studentId.isBlank() || subjectId == null || subjectId.isBlank()) {
            throw ApiError.invalid("Chọn môn học và sinh viên cần xác thực khuôn mặt.");
        }
        String student = studentId.strip();
        String subject = subjectId.strip();
        LocalDate date = checkinDate == null ? ZonedDateTime.now(LOCAL_ZONE).toLocalDate() : checkinDate;

        return tx.execute(status -> {
            subjects.checkAccess(actor, subject, false);
            boolean activeStudent = db.sql("SELECT EXISTS (SELECT 1 FROM student WHERE student_id = :id AND deleted_at IS NULL)")
                    .param("id", student).query(Boolean.class).single();
            if (!activeStudent) throw new ApiError(404, "NOT_FOUND", "Không tìm thấy sinh viên.");
            boolean enrolled = db.sql("SELECT EXISTS (SELECT 1 FROM enrollment WHERE subject_id = :subject AND student_id = :student)")
                    .param("subject", subject).param("student", student).query(Boolean.class).single();
            if (!enrolled) throw new ApiError(422, "NOT_ENROLLED", "Sinh viên chưa ghi danh môn này.");

            StoredTemplate template = findTemplate(student).orElseThrow(() -> new ApiError(
                    422, "FACE_NOT_ENROLLED",
                    "Sinh viên chưa có mẫu khuôn mặt hợp lệ trên server. Hãy cập nhật ảnh chân dung rõ một khuôn mặt trước."));

            boolean alreadyCheckedIn = db.sql("""
                    SELECT EXISTS (SELECT 1 FROM checkin_history
                        WHERE subject_id = :subject AND checkin_date = :date AND student_id = :student AND deleted_at IS NULL)
                    """).param("subject", subject).param("date", date).param("student", student).query(Boolean.class).single();
            if (alreadyCheckedIn) {
                throw new ApiError(409, "CHECKIN_ALREADY_EXISTS", "Sinh viên đã được ghi nhận điểm danh cho ngày này.");
            }

            UUID sessionId = UUID.randomUUID();
            OffsetDateTime expiresAt = OffsetDateTime.ofInstant(Instant.now().plus(SESSION_TTL), ZoneOffset.UTC);
            db.sql("""
                    INSERT INTO attendance_verification_session (id, student_id, subject_id, checkin_date, issued_by, expires_at)
                    VALUES (:id, :student, :subject, :date, :actor, :expires)
                    """).param("id", sessionId).param("student", student).param("subject", subject)
                    .param("date", date).param("actor", actor.adminId()).param("expires", expiresAt).update();
            return new SessionIssued(sessionId, student, subject, date, expiresAt, template.modelVersion());
        });
    }

    public VerifiedCheckin verifyAndRecord(Account actor, UUID sessionId, MultipartFile file) {
        if (sessionId == null) throw ApiError.invalid("Thiếu mã phiên xác thực khuôn mặt.");
        PhotoNormalizer.NormalizedImage frame = PhotoNormalizer.normalize(file);

        ClaimedSession claimed = claimSession(actor, sessionId);
        StoredTemplate template = findTemplate(claimed.studentId()).orElseThrow(() -> {
            recordOutcome(sessionId, "FACE_NOT_ENROLLED");
            return new ApiError(422, "FACE_NOT_ENROLLED", "Sinh viên chưa có mẫu khuôn mặt hợp lệ.");
        });

        AiClient.VerifyProbe probe;
        try {
            probe = ai.verifyLivenessAndEmbed(frame.bytes(), frame.contentType());
        } catch (ApiError failure) {
            recordOutcome(sessionId, failure.code());
            throw failure;
        }

        if (!probe.isReal()) {
            recordOutcome(sessionId, "LIVENESS_FAILED");
            throw new ApiError(422, "LIVENESS_FAILED",
                    "Ảnh không đạt kiểm tra chống giả mạo (MiniVision). Vui lòng thực hiện lại phiên xác thực.");
        }
        if (!template.modelVersion().equals(probe.modelVersion())) {
            recordOutcome(sessionId, "EMBEDDING_MODEL_MISMATCH");
            throw new ApiError(409, "EMBEDDING_MODEL_MISMATCH",
                    "Phiên bản mô hình nhận diện đã thay đổi. Vui lòng cập nhật lại ảnh tham chiếu của sinh viên.");
        }

        double similarity = BiometricMath.cosineSimilarity(template.embedding(), probe.embedding());
        if (similarity < BiometricMath.MATCH_THRESHOLD) {
            recordOutcome(sessionId, "FACE_MISMATCH");
            long pct = Math.max(0, Math.round(similarity * 100));
            throw new ApiError(422, "FACE_MISMATCH",
                    "Khuôn mặt không khớp với hồ sơ sinh viên đã chọn (độ tương đồng " + pct + "%).");
        }

        return tx.execute(status -> {
            var recorded = attendance.recordBiometric(actor, claimed.studentId(), claimed.subjectId(),
                    claimed.checkinDate(), sessionId, (float) probe.realScore(), (float) similarity, probe.modelVersion());
            db.sql("UPDATE attendance_verification_session SET outcome = 'VERIFIED' WHERE id = :id")
                    .param("id", sessionId).update();
            return new VerifiedCheckin(recorded.receipt(), recorded.created(),
                    Math.round(probe.realScore() * 10000.0) / 10000.0,
                    Math.round(similarity * 10000.0) / 10000.0,
                    probe.modelVersion());
        });
    }

    private ClaimedSession claimSession(Account actor, UUID sessionId) {
        return tx.execute(status -> {
            ClaimedSession existing = db.sql("SELECT * FROM attendance_verification_session WHERE id = :id FOR UPDATE")
                    .param("id", sessionId).query((row, idx) -> new ClaimedSession(
                            row.getObject("id", UUID.class),
                            row.getString("student_id"),
                            row.getString("subject_id"),
                            row.getObject("checkin_date", LocalDate.class),
                            row.getString("issued_by"),
                            row.getObject("expires_at", OffsetDateTime.class),
                            row.getObject("consumed_at", OffsetDateTime.class)))
                    .optional().orElseThrow(() -> new ApiError(404, "NOT_FOUND", "Không tìm thấy phiên xác thực."));
            if (!actor.isSuperAdmin() && !actor.adminId().equals(existing.issuedBy())) {
                throw new ApiError(403, "FORBIDDEN", "Phiên xác thực thuộc tài khoản khác.");
            }
            if (existing.consumedAt() != null) {
                throw new ApiError(409, "SESSION_ALREADY_USED", "Phiên xác thực đã được sử dụng. Hãy mở phiên mới.");
            }
            if (!existing.expiresAt().toInstant().isAfter(Instant.now())) {
                db.sql("UPDATE attendance_verification_session SET consumed_at = now(), outcome = 'EXPIRED' WHERE id = :id")
                        .param("id", sessionId).update();
                throw new ApiError(422, "SESSION_EXPIRED", "Phiên xác thực đã hết hạn (90 giây). Vui lòng thử lại.");
            }
            db.sql("UPDATE attendance_verification_session SET consumed_at = now(), outcome = 'CLAIMED' WHERE id = :id")
                    .param("id", sessionId).update();
            return existing;
        });
    }

    private void recordOutcome(UUID sessionId, String outcome) {
        tx.executeWithoutResult(status -> db.sql("UPDATE attendance_verification_session SET outcome = :outcome WHERE id = :id")
                .param("id", sessionId).param("outcome", outcome).update());
    }
}
