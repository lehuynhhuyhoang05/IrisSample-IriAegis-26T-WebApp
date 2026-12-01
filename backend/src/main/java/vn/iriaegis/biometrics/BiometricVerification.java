package vn.iriaegis.biometrics;

import java.sql.Types;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.json.JsonMapper;
import vn.iriaegis.attendance.Attendance;
import vn.iriaegis.attendance.ClassSessions;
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
    private final ClassSessions classSessions;
    private final AiClient ai;
    private final JsonMapper json;

    BiometricVerification(JdbcClient db, TransactionTemplate tx, Subjects subjects,
                          Attendance attendance, ClassSessions classSessions, AiClient ai, JsonMapper json) {
        this.db = db;
        this.tx = tx;
        this.subjects = subjects;
        this.attendance = attendance;
        this.classSessions = classSessions;
        this.ai = ai;
        this.json = json;
    }

    public record EnrollmentResult(boolean faceEnrolled, String modelVersion, String warning) {}
    public record StoredTemplate(String studentId, String fullName, String modelVersion, float[] embedding) {}
    private record HnswCandidate(String studentId, String fullName, double similarity) {}
    private record MatchCandidate(String studentId, String fullName, double bestScore, double secondScore, int candidateCount) {}
    public record SessionIssued(UUID sessionId, String studentId, String subjectId, LocalDate checkinDate,
                                OffsetDateTime expiresAt, String modelVersion) {}
    public record VerifiedCheckin(Attendance.Receipt checkin, boolean created, double livenessScore,
                                  double faceSimilarity, double faceConfidence, String modelVersion) {}
    public record IdentifiedCheckin(Attendance.Receipt checkin, boolean created, boolean alreadyCheckedIn,
                                    String studentId, String fullName, String attendanceStatus,
                                    double livenessScore, double faceSimilarity, double faceConfidence,
                                    String modelVersion) {}
    private record ClaimedSession(UUID id, String studentId, String subjectId, LocalDate checkinDate,
                                  String issuedBy, OffsetDateTime expiresAt, OffsetDateTime consumedAt) {}

    public EnrollmentResult syncPhotoTemplate(String studentId, byte[] normalizedBytes, MediaType contentType) {
        db.sql("DELETE FROM student_face_embedding WHERE student_id = :id").param("id", studentId).update();
        try {
            AiClient.EmbedResult embedded = ai.embed(normalizedBytes, contentType);
            if (embedded == null) {
                return new EnrollmentResult(false, null, "Dịch vụ AI chưa phản hồi mẫu khuôn mặt.");
            }
            assertNoDuplicateEnrollment(studentId, embedded.modelVersion(), embedded.embedding(), true);
            String pgArray = BiometricMath.toPostgresRealArray(embedded.embedding());
            String pgVec = embedded.embedding().length == BiometricMath.DIMENSIONS
                    ? BiometricMath.toPgVectorLiteral(embedded.embedding())
                    : null;
            Double qualityScore = embedded.qualityScore();
            String qualityMeta = embedded.qualityMetaJson();
            db.sql("""
                    INSERT INTO student_face_embedding (
                        student_id, model_version, embedding, embedding_vec, quality_score, quality_meta, updated_at
                    )
                    VALUES (:id, :version, :embedding::real[], cast(:embeddingVec AS vector), :qualityScore, cast(:qualityMeta AS jsonb), now())
                    ON CONFLICT (student_id) DO UPDATE
                        SET model_version = excluded.model_version,
                            embedding = excluded.embedding,
                            embedding_vec = excluded.embedding_vec,
                            quality_score = excluded.quality_score,
                            quality_meta = excluded.quality_meta,
                            updated_at = now()
                    """).param("id", studentId).param("version", embedded.modelVersion())
                    .param("embedding", pgArray)
                    .param("embeddingVec", pgVec, Types.VARCHAR)
                    .param("qualityScore", qualityScore, Types.DOUBLE)
                    .param("qualityMeta", qualityMeta, Types.VARCHAR)
                    .update();
            return new EnrollmentResult(true, embedded.modelVersion(), null);
        } catch (ApiError failure) {
            if ("DUPLICATE_FACE".equals(failure.code())) throw failure;
            return new EnrollmentResult(false, null, failure.getMessage());
        }
    }

    public Optional<StoredTemplate> findTemplate(String studentId) {
        return db.sql("""
                SELECT fe.student_id, st.full_name, fe.model_version, array_to_json(fe.embedding)::text AS embedding_json
                FROM student_face_embedding fe JOIN student st USING (student_id)
                WHERE fe.student_id = :id AND st.deleted_at IS NULL
                """).param("id", studentId).query((row, index) -> new StoredTemplate(
                row.getString("student_id"),
                row.getString("full_name"),
                row.getString("model_version"),
                json.readValue(row.getString("embedding_json"), float[].class))).optional();
    }

    public void unlockFace(String studentId) {
        db.sql("UPDATE student_face_embedding SET face_locked = false, updated_at = now() WHERE student_id = :id")
                .param("id", studentId).update();
    }

    public EnrollmentResult enrollSelfFace(String studentId, MultipartFile file) {
        Boolean locked = db.sql("SELECT face_locked FROM student_face_embedding WHERE student_id = :id")
                .param("id", studentId).query(Boolean.class).optional().orElse(false);
        if (Boolean.TRUE.equals(locked)) {
            throw new ApiError(403, "FACE_LOCKED",
                    "Dữ liệu khuôn mặt của bạn đã được khóa sau khi đăng ký. Liên hệ giảng viên nếu cần đăng ký lại.");
        }
        PhotoNormalizer.NormalizedImage frame = PhotoNormalizer.normalize(file);
        AiClient.VerifyProbe probe = ai.verifyLivenessAndEmbed(frame.bytes(), frame.contentType());
        if (!probe.isReal()) {
            throw new ApiError(422, "LIVENESS_FAILED",
                    "Ảnh không đạt kiểm tra người thật. Hãy chụp trực tiếp trước camera, không dùng ảnh qua màn hình.");
        }
        String pgArray = BiometricMath.toPostgresRealArray(probe.embedding());
        String pgVec = probe.embedding().length == BiometricMath.DIMENSIONS
                ? BiometricMath.toPgVectorLiteral(probe.embedding())
                : null;
        return tx.execute(status -> {
            Boolean lockedNow = db.sql("SELECT face_locked FROM student_face_embedding WHERE student_id = :id FOR UPDATE")
                    .param("id", studentId).query(Boolean.class).optional().orElse(false);
            if (Boolean.TRUE.equals(lockedNow)) {
                throw new ApiError(403, "FACE_LOCKED",
                        "Dữ liệu khuôn mặt của bạn đã được khóa sau khi đăng ký. Liên hệ giảng viên nếu cần đăng ký lại.");
            }
            assertNoDuplicateEnrollment(studentId, probe.modelVersion(), probe.embedding(), false);
            db.sql("""
                    INSERT INTO student_photo (student_id, content_type, image) VALUES (:id, :type, :image)
                    ON CONFLICT (student_id) DO UPDATE SET content_type = excluded.content_type, image = excluded.image
                    """).param("id", studentId).param("type", frame.contentType().toString())
                    .param("image", frame.bytes()).update();
            db.sql("UPDATE student SET photo_path = :path, updated_at = now(), seq = seq + 1 WHERE student_id = :id")
                    .param("id", studentId).param("path", "/students/" + studentId + "/photo").update();
            db.sql("""
                    INSERT INTO student_face_embedding (student_id, model_version, embedding, embedding_vec, face_locked, updated_at)
                    VALUES (:id, :version, :embedding::real[], cast(:embeddingVec AS vector), true, now())
                    ON CONFLICT (student_id) DO UPDATE
                        SET model_version = excluded.model_version, embedding = excluded.embedding,
                            embedding_vec = excluded.embedding_vec,
                            quality_score = null, quality_meta = null,
                            face_locked = true, updated_at = now()
                    """).param("id", studentId).param("version", probe.modelVersion())
                    .param("embedding", pgArray)
                    .param("embeddingVec", pgVec, Types.VARCHAR).update();
            return new EnrollmentResult(true, probe.modelVersion(), null);
        });
    }

    /**
     * Kiosk 1:N classroom identification: matches a live camera frame against all enrolled
     * students in the given subject with a top-1 vs top-2 margin guard.
     */
    public IdentifiedCheckin identifyAndRecord(Account actor, String subjectId, UUID classSessionId, MultipartFile file) {
        if (subjectId == null || subjectId.isBlank()) {
            throw ApiError.invalid("Chọn môn học để mở Kiosk nhận diện.");
        }
        String subject = subjectId.strip();
        subjects.checkAccess(actor, subject, false);
        PhotoNormalizer.NormalizedImage frame = PhotoNormalizer.normalize(file);

        AiClient.VerifyProbe probe = ai.verifyLivenessAndEmbed(frame.bytes(), frame.contentType());
        if (!probe.isReal()) {
            throw new ApiError(422, "LIVENESS_FAILED",
                    "Ảnh không đạt kiểm tra chống giả mạo. Hãy nhìn thẳng trực tiếp vào camera.");
        }

        MatchCandidate best = findBestMatchInSubject(subject, probe.modelVersion(), probe.embedding());
        if (best == null) {
            throw new ApiError(422, "NO_ENROLLED_FACES",
                    "Lớp này chưa có sinh viên nào đăng ký khuôn mặt.");
        }

        BiometricMath.ModelProfile profile = BiometricMath.profileFor(probe.modelVersion());
        if (best.bestScore() < profile.matchThreshold()) {
            throw new ApiError(422, "FACE_NOT_RECOGNIZED",
                    "Không nhận diện được sinh viên nào trong lớp khớp với khuôn mặt này.");
        }
        if (best.candidateCount() >= 2 && (best.bestScore() - best.secondScore()) < profile.identifyMargin()) {
            throw new ApiError(422, "AMBIGUOUS_MATCH",
                    "Khuôn mặt gần khớp với nhiều sinh viên. Vui lòng đứng gần camera hơn hoặc xác nhận thủ công.");
        }

        ClassSessions.SessionRecord openSession = classSessionId != null
                ? classSessions.findById(classSessionId).filter(s -> subject.equals(s.subjectId()) && "OPEN".equals(s.status())).orElse(null)
                : classSessions.findOpenBySubject(subject).orElse(null);

        LocalDate date = openSession != null ? openSession.sessionDate() : ZonedDateTime.now(LOCAL_ZONE).toLocalDate();
        String attStatus = openSession != null && openSession.isLate(Instant.now()) ? "LATE" : "ON_TIME";
        UUID linkedSessionId = openSession != null ? openSession.id() : null;

        double finalBest = best.bestScore();
        double confidence = BiometricMath.calibratedConfidence(finalBest, probe.modelVersion());
        String probePg = BiometricMath.toPostgresRealArray(probe.embedding());
        return tx.execute(status -> {
            assertNoSessionProxyCheckin(subject, date, best.studentId(), probe.modelVersion(), probe.embedding());
            var written = attendance.recordClassroomBiometric(
                    actor.adminId(), best.studentId(), subject, date, linkedSessionId,
                    "KIOSK_FACE", attStatus, (float) probe.realScore(), (float) finalBest,
                    (float) confidence, probe.modelVersion(), probePg);
            return new IdentifiedCheckin(
                    written.receipt(), written.created(), !written.created(),
                    best.studentId(), best.fullName(), written.receipt().attendanceStatus(),
                    Math.round(probe.realScore() * 10000.0) / 10000.0,
                    Math.round(finalBest * 10000.0) / 10000.0,
                    confidence,
                    probe.modelVersion());
        });
    }

    private MatchCandidate findBestMatchInSubject(String subject, String modelVersion, float[] probeEmbedding) {
        if (probeEmbedding.length == BiometricMath.DIMENSIONS) {
            String probeVec = BiometricMath.toPgVectorLiteral(probeEmbedding);
            return tx.execute(status -> {
                db.sql("SET LOCAL hnsw.ef_search = 64").update();
                db.sql("SET LOCAL hnsw.iterative_scan = relaxed_order").update();
                List<HnswCandidate> top2 = db.sql("""
                        SELECT fe.student_id, st.full_name,
                               1.0 - (fe.embedding_vec <=> cast(:probe AS vector)) AS similarity
                        FROM enrollment e
                        JOIN student st USING (student_id)
                        JOIN student_face_embedding fe USING (student_id)
                        WHERE e.subject_id = :subject AND st.deleted_at IS NULL
                          AND fe.model_version = :version AND fe.embedding_vec IS NOT NULL
                        ORDER BY fe.embedding_vec <=> cast(:probe AS vector)
                        LIMIT 2
                        """).param("subject", subject).param("version", modelVersion).param("probe", probeVec)
                        .query((row, idx) -> new HnswCandidate(
                                row.getString("student_id"),
                                row.getString("full_name"),
                                row.getDouble("similarity")))
                        .list();
                if (top2.isEmpty()) {
                    return null;
                }
                HnswCandidate first = top2.get(0);
                double secondScore = top2.size() >= 2 ? top2.get(1).similarity() : -1.0;
                return new MatchCandidate(first.studentId(), first.fullName(), first.similarity(), secondScore, top2.size());
            });
        }

        List<StoredTemplate> roster = db.sql("""
                SELECT fe.student_id, st.full_name, fe.model_version, array_to_json(fe.embedding)::text AS embedding_json
                FROM enrollment e
                JOIN student st USING (student_id)
                JOIN student_face_embedding fe USING (student_id)
                WHERE e.subject_id = :subject AND st.deleted_at IS NULL AND fe.model_version = :version
                """).param("subject", subject).param("version", modelVersion)
                .query((row, idx) -> new StoredTemplate(
                        row.getString("student_id"), row.getString("full_name"),
                        row.getString("model_version"),
                        json.readValue(row.getString("embedding_json"), float[].class)))
                .list();
        if (roster.isEmpty()) {
            return null;
        }
        StoredTemplate best = null;
        double bestScore = -1.0;
        double secondScore = -1.0;
        for (StoredTemplate candidate : roster) {
            double score = BiometricMath.cosineSimilarity(candidate.embedding(), probeEmbedding);
            if (score > bestScore) {
                secondScore = bestScore;
                bestScore = score;
                best = candidate;
            } else if (score > secondScore) {
                secondScore = score;
            }
        }
        return best == null ? null : new MatchCandidate(best.studentId(), best.fullName(), bestScore, secondScore, roster.size());
    }

    /**
     * Student QR self-check-in: verifies rotating 20s QR TOTP, live PAD, and 1:1 face match.
     */
    public IdentifiedCheckin verifyQrCheckin(UUID classSessionId, String qrCode, String studentId, MultipartFile file) {
        if (studentId == null || studentId.isBlank()) {
            throw ApiError.invalid("Nhập mã sinh viên để điểm danh.");
        }
        String student = studentId.strip();
        ClassSessions.SessionRecord session = classSessions.requireOpenQrSession(classSessionId, qrCode);

        boolean enrolled = db.sql("SELECT EXISTS (SELECT 1 FROM enrollment WHERE subject_id = :subject AND student_id = :student)")
                .param("subject", session.subjectId()).param("student", student).query(Boolean.class).single();
        if (!enrolled) {
            throw new ApiError(422, "NOT_ENROLLED", "Bạn không có tên trong danh sách ghi danh của môn này.");
        }

        StoredTemplate template = findTemplate(student).orElseThrow(() -> new ApiError(
                422, "FACE_NOT_ENROLLED",
                "Bạn chưa đăng ký khuôn mặt. Hãy đăng nhập Cổng Sinh viên để đăng ký khuôn mặt trước."));

        PhotoNormalizer.NormalizedImage frame = PhotoNormalizer.normalize(file);
        AiClient.VerifyProbe probe = ai.verifyLivenessAndEmbed(frame.bytes(), frame.contentType());
        if (!probe.isReal()) {
            throw new ApiError(422, "LIVENESS_FAILED",
                    "Ảnh không đạt kiểm tra người thật. Vui lòng chụp trực tiếp trước camera.");
        }
        if (!template.modelVersion().equals(probe.modelVersion())) {
            throw new ApiError(409, "EMBEDDING_MODEL_MISMATCH",
                    "Dữ liệu khuôn mặt cần được cập nhật lại. Liên hệ giảng viên để mở khóa.");
        }

        BiometricMath.ModelProfile profile = BiometricMath.profileFor(probe.modelVersion());
        double similarity = BiometricMath.cosineSimilarity(template.embedding(), probe.embedding());
        double confidence = BiometricMath.calibratedConfidence(similarity, probe.modelVersion());
        if (similarity < profile.matchThreshold()) {
            long pct = Math.max(0, Math.round(confidence * 100));
            throw new ApiError(422, "FACE_MISMATCH",
                    "Khuôn mặt không khớp với hồ sơ sinh viên " + student + " (độ tin cậy " + pct + "%).");
        }

        String attStatus = session.isLate(Instant.now()) ? "LATE" : "ON_TIME";
        String probePg = BiometricMath.toPostgresRealArray(probe.embedding());
        return tx.execute(status -> {
            assertNoSessionProxyCheckin(session.subjectId(), session.sessionDate(), student,
                    probe.modelVersion(), probe.embedding());
            var written = attendance.recordClassroomBiometric(
                    session.openedBy(), student, session.subjectId(), session.sessionDate(),
                    session.id(), "QR_FACE", attStatus,
                    (float) probe.realScore(), (float) similarity, (float) confidence,
                    probe.modelVersion(), probePg);
            return new IdentifiedCheckin(
                    written.receipt(), written.created(), !written.created(),
                    student, template.fullName(), written.receipt().attendanceStatus(),
                    Math.round(probe.realScore() * 10000.0) / 10000.0,
                    Math.round(similarity * 10000.0) / 10000.0,
                    confidence,
                    probe.modelVersion());
        });
    }

    private void assertNoDuplicateEnrollment(String studentId, String modelVersion, float[] embedding,
                                             boolean revealOwner) {
        tx.executeWithoutResult(status -> {
            // Serialize concurrent face enrollments so two simultaneous requests with the same face cannot race past the check.
            db.sql("SELECT pg_advisory_xact_lock(hashtext('iriaegis:face-enroll'))::text").query(String.class).optional();
            BiometricMath.ModelProfile profile = BiometricMath.profileFor(modelVersion);
            String duplicateId = null;
            String duplicateName = null;
            double highest = -1.0;

            if (embedding.length == BiometricMath.DIMENSIONS) {
                db.sql("SET LOCAL hnsw.ef_search = 64").update();
                db.sql("SET LOCAL hnsw.iterative_scan = relaxed_order").update();
                String probeVec = BiometricMath.toPgVectorLiteral(embedding);
                HnswCandidate nearest = db.sql("""
                        SELECT fe.student_id, st.full_name,
                               1.0 - (fe.embedding_vec <=> cast(:probe AS vector)) AS similarity
                        FROM student_face_embedding fe
                        JOIN student st USING (student_id)
                        WHERE fe.student_id <> :id AND st.deleted_at IS NULL
                          AND fe.model_version = :version AND fe.embedding_vec IS NOT NULL
                        ORDER BY fe.embedding_vec <=> cast(:probe AS vector)
                        LIMIT 1
                        """).param("id", studentId).param("version", modelVersion).param("probe", probeVec)
                        .query((row, idx) -> new HnswCandidate(
                                row.getString("student_id"),
                                row.getString("full_name"),
                                row.getDouble("similarity")))
                        .optional().orElse(null);
                if (nearest != null && nearest.similarity() >= profile.duplicateEnrollThreshold()) {
                    highest = nearest.similarity();
                    duplicateId = nearest.studentId();
                    duplicateName = nearest.fullName();
                }
            } else {
                List<StoredTemplate> others = db.sql("""
                        SELECT fe.student_id, st.full_name, fe.model_version, array_to_json(fe.embedding)::text AS embedding_json
                        FROM student_face_embedding fe JOIN student st USING (student_id)
                        WHERE fe.student_id <> :id AND st.deleted_at IS NULL AND fe.model_version = :version
                        """).param("id", studentId).param("version", modelVersion)
                        .query((row, idx) -> new StoredTemplate(
                                row.getString("student_id"), row.getString("full_name"),
                                row.getString("model_version"),
                                json.readValue(row.getString("embedding_json"), float[].class)))
                        .list();
                for (StoredTemplate other : others) {
                    double sim = BiometricMath.cosineSimilarity(other.embedding(), embedding);
                    if (sim >= profile.duplicateEnrollThreshold() && sim > highest) {
                        highest = sim;
                        duplicateId = other.studentId();
                        duplicateName = other.fullName();
                    }
                }
            }

            if (duplicateId != null) {
                long pct = Math.max(0, Math.round(BiometricMath.calibratedConfidence(highest, modelVersion) * 100));
                String msg = revealOwner
                        ? "Khuôn mặt này đã trùng với sinh viên " + duplicateName + " ("
                                + duplicateId + ", độ tin cậy khớp " + pct
                                + "%). Mỗi người chỉ được đăng ký cho một hồ sơ sinh viên."
                        : "Khuôn mặt này đã trùng với một hồ sơ sinh viên khác trong hệ thống. Liên hệ giảng viên để xử lý.";
                throw new ApiError(409, "DUPLICATE_FACE", msg);
            }
        });
    }

    private void assertNoSessionProxyCheckin(String subjectId, LocalDate date, String studentId,
                                             String modelVersion, float[] probeEmbedding) {
        // Serialize biometric check-ins within the same (subject, date) so two concurrent proxy requests cannot race.
        db.sql("SELECT pg_advisory_xact_lock(hashtext(:lockKey))::text")
                .param("lockKey", "iriaegis:checkin:" + subjectId + ":" + date)
                .query(String.class).optional();
        List<StoredTemplate> checkedToday = db.sql("""
                SELECT c.student_id, c.student_name AS full_name, c.model_version,
                       array_to_json(c.probe_embedding)::text AS embedding_json
                FROM checkin_history c
                WHERE c.subject_id = :subject AND c.checkin_date = :date
                  AND c.student_id <> :student AND c.deleted_at IS NULL
                  AND c.probe_embedding IS NOT NULL AND c.model_version = :version
                """).param("subject", subjectId).param("date", date)
                .param("student", studentId).param("version", modelVersion)
                .query((row, idx) -> new StoredTemplate(
                        row.getString("student_id"), row.getString("full_name"),
                        row.getString("model_version"),
                        json.readValue(row.getString("embedding_json"), float[].class)))
                .list();

        BiometricMath.ModelProfile profile = BiometricMath.profileFor(modelVersion);
        for (StoredTemplate other : checkedToday) {
            double sim = BiometricMath.cosineSimilarity(other.embedding(), probeEmbedding);
            if (sim >= profile.proxyCheckinThreshold()) {
                long pct = Math.max(0, Math.round(BiometricMath.calibratedConfidence(sim, modelVersion) * 100));
                throw new ApiError(409, "PROXY_CHECKIN_DETECTED",
                        "Khuôn mặt vừa chụp trùng với sinh viên " + other.fullName() + " ("
                                + other.studentId() + ", " + pct
                                + "%) đã điểm danh trong buổi học này. Không thể dùng một khuôn mặt điểm danh cho hai sinh viên.");
            }
        }
    }

    public SessionIssued startSession(Account actor, String studentId, String subjectId, LocalDate checkinDate) {
        if (studentId == null || studentId.isBlank() || subjectId == null || subjectId.isBlank()) {
            throw ApiError.invalid("Chọn môn học và sinh viên cần xác thực khuôn mặt.");
        }
        String student = studentId.strip();
        String subject = subjectId.strip();
        LocalDate today = ZonedDateTime.now(LOCAL_ZONE).toLocalDate();
        LocalDate date = checkinDate == null ? today : checkinDate;
        if (date.isAfter(today.plusDays(1))) {
            throw ApiError.invalid("Ngày điểm danh không được ở tương lai.");
        }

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

        BiometricMath.ModelProfile profile = BiometricMath.profileFor(probe.modelVersion());
        double similarity = BiometricMath.cosineSimilarity(template.embedding(), probe.embedding());
        double confidence = BiometricMath.calibratedConfidence(similarity, probe.modelVersion());
        if (similarity < profile.matchThreshold()) {
            recordOutcome(sessionId, "FACE_MISMATCH");
            long pct = Math.max(0, Math.round(confidence * 100));
            throw new ApiError(422, "FACE_MISMATCH",
                    "Khuôn mặt không khớp với hồ sơ sinh viên đã chọn (độ tin cậy " + pct + "%).");
        }

        String probePg = BiometricMath.toPostgresRealArray(probe.embedding());
        return tx.execute(status -> {
            assertNoSessionProxyCheckin(claimed.subjectId(), claimed.checkinDate(), claimed.studentId(),
                    probe.modelVersion(), probe.embedding());
            var recorded = attendance.recordBiometric(actor, claimed.studentId(), claimed.subjectId(),
                    claimed.checkinDate(), sessionId, (float) probe.realScore(), (float) similarity,
                    (float) confidence, probe.modelVersion(), probePg);
            db.sql("UPDATE attendance_verification_session SET outcome = 'VERIFIED' WHERE id = :id")
                    .param("id", sessionId).update();
            return new VerifiedCheckin(recorded.receipt(), recorded.created(),
                    Math.round(probe.realScore() * 10000.0) / 10000.0,
                    Math.round(similarity * 10000.0) / 10000.0,
                    confidence,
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
