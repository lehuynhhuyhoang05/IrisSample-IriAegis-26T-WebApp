package vn.iriaegis.attendance;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.iriaegis.auth.Account;
import vn.iriaegis.catalog.Subjects;
import vn.iriaegis.web.ApiError;
import vn.iriaegis.web.PageResult;
import vn.iriaegis.web.QueryParams;

@Service
public class Attendance {
    private static final ZoneId LOCAL_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "checkin_date", "c.checkin_date",
            "checkin_time", "c.checkin_time",
            "updated_at", "c.updated_at");

    private final JdbcClient db;
    private final Subjects subjects;

    Attendance(JdbcClient db, Subjects subjects) {
        this.db = db;
        this.subjects = subjects;
    }

    record Input(String studentId, String subjectId, LocalDate checkinDate, LocalTime checkinTime, UUID uuid) {}
    public record Receipt(long checkinId, UUID uuid, String studentId, String studentName, String subjectId,
                          LocalDate checkinDate, @JsonFormat(pattern = "HH:mm:ss") LocalTime checkinTime, String status,
                          String attendanceStatus, String verificationMethod, Float livenessScore, Float faceSimilarity,
                          OffsetDateTime updatedAt, OffsetDateTime deletedAt) {}
    public record WriteResult(Receipt receipt, boolean created) {}
    public record StudentTotal(String studentId, String fullName, long presentCount, long absentCount, double attendanceRate) {}
    public record Summary(String subjectId, long totalSessions, List<StudentTotal> items) {}

    @Transactional
    WriteResult record(Account actor, Input input) {
        if (blank(input.studentId()) || blank(input.subjectId()) || input.uuid() == null) {
            throw ApiError.invalid("Chọn môn, sinh viên và gửi mã yêu cầu điểm danh.");
        }
        if (input.checkinTime() != null && input.checkinTime().getNano() != 0) {
            throw ApiError.invalid("Giờ điểm danh dùng độ chính xác đến giây.");
        }

        subjects.checkAccess(actor, input.subjectId(), false);
        var student = db.sql("SELECT full_name FROM student WHERE student_id = :id AND deleted_at IS NULL FOR SHARE")
                .param("id", input.studentId()).query(String.class).optional();
        subjects.checkAccess(actor, input.subjectId(), true);

        var prior = byUuid(input.uuid());
        if (prior.isPresent()) return replay(input, prior.orElseThrow());
        String name = student.orElseThrow(() -> new ApiError(404, "NOT_FOUND", "Không tìm thấy sinh viên."));
        boolean enrolled = db.sql("""
                SELECT EXISTS (SELECT 1 FROM enrollment WHERE subject_id = :subject AND student_id = :student)
                """).param("subject", input.subjectId()).param("student", input.studentId()).query(Boolean.class).single();
        if (!enrolled) throw new ApiError(422, "NOT_ENROLLED", "Sinh viên chưa ghi danh môn này.");

        var now = ZonedDateTime.now(LOCAL_ZONE);
        LocalDate date = input.checkinDate() == null ? now.toLocalDate() : input.checkinDate();
        if (date.isAfter(now.toLocalDate().plusDays(1))) {
            throw ApiError.invalid("Ngày điểm danh không được ở tương lai.");
        }
        LocalTime time = input.checkinTime() == null ? now.toLocalTime().truncatedTo(ChronoUnit.SECONDS) : input.checkinTime();
        var openSession = findActiveSessionForDate(input.subjectId(), date);
        String attendanceStatus = openSession.map(s -> s.isLate(java.time.Instant.now()) ? "LATE" : "ON_TIME").orElse("ON_TIME");
        UUID classSessionId = openSession.map(ClassSessions.SessionRecord::id).orElse(null);
        var created = db.sql("""
                INSERT INTO checkin_history (
                    uuid, student_id, student_name, subject_id, checkin_date, checkin_time, recorded_by,
                    attendance_status, class_session_id
                )
                VALUES (:uuid, :student, :name, :subject, :date, :time, :actor, :attStatus, :classSession)
                ON CONFLICT DO NOTHING RETURNING *
                """).param("uuid", input.uuid()).param("student", input.studentId()).param("name", name)
                .param("subject", input.subjectId()).param("date", date).param("time", time).param("actor", actor.adminId())
                .param("attStatus", attendanceStatus).param("classSession", classSessionId, Types.OTHER)
                .query(Attendance::read).optional();
        if (created.isPresent()) return new WriteResult(created.orElseThrow(), true);
        return byUuid(input.uuid()).map(receipt -> replay(input, receipt))
                .orElseThrow(() -> new ApiError(409, "CHECKIN_ALREADY_EXISTS", "Sinh viên đã được ghi nhận cho ngày này."));
    }

    @Transactional
    public WriteResult recordBiometric(Account actor, String studentId, String subjectId, LocalDate checkinDate,
                                       UUID sessionId, float livenessScore, float faceSimilarity,
                                       float faceConfidence, String modelVersion, String probeEmbeddingPgArray) {
        subjects.checkAccess(actor, subjectId, false);
        String name = db.sql("SELECT full_name FROM student WHERE student_id = :id AND deleted_at IS NULL FOR SHARE")
                .param("id", studentId).query(String.class).optional()
                .orElseThrow(() -> new ApiError(404, "NOT_FOUND", "Không tìm thấy sinh viên."));
        subjects.checkAccess(actor, subjectId, true);
        boolean enrolled = db.sql("SELECT EXISTS (SELECT 1 FROM enrollment WHERE subject_id = :subject AND student_id = :student)")
                .param("subject", subjectId).param("student", studentId).query(Boolean.class).single();
        if (!enrolled) throw new ApiError(422, "NOT_ENROLLED", "Sinh viên chưa ghi danh môn này.");

        var now = ZonedDateTime.now(LOCAL_ZONE);
        LocalDate date = checkinDate == null ? now.toLocalDate() : checkinDate;
        LocalTime time = now.toLocalTime().truncatedTo(ChronoUnit.SECONDS);
        var openSession = findActiveSessionForDate(subjectId, date);
        String attendanceStatus = openSession.map(s -> s.isLate(java.time.Instant.now()) ? "LATE" : "ON_TIME").orElse("ON_TIME");
        UUID classSessionId = openSession.map(ClassSessions.SessionRecord::id).orElse(null);
        var created = db.sql("""
                INSERT INTO checkin_history (
                    uuid, student_id, student_name, subject_id, checkin_date, checkin_time, recorded_by,
                    verification_method, attendance_status, class_session_id,
                    liveness_score, face_similarity, face_confidence, model_version, verification_session_id, probe_embedding
                )
                VALUES (:uuid, :student, :name, :subject, :date, :time, :actor,
                        'FACE_LIVENESS', :attStatus, :classSession,
                        :liveness, :similarity, :confidence, :version, :session, cast(:probeEmbedding AS real[]))
                ON CONFLICT DO NOTHING RETURNING *
                """).param("uuid", sessionId).param("student", studentId).param("name", name)
                .param("subject", subjectId).param("date", date).param("time", time).param("actor", actor.adminId())
                .param("attStatus", attendanceStatus).param("classSession", classSessionId, Types.OTHER)
                .param("liveness", livenessScore).param("similarity", faceSimilarity).param("confidence", faceConfidence)
                .param("version", modelVersion).param("session", sessionId)
                .param("probeEmbedding", probeEmbeddingPgArray, Types.VARCHAR)
                .query(Attendance::read).optional();
        if (created.isPresent()) return new WriteResult(created.orElseThrow(), true);
        throw new ApiError(409, "CHECKIN_ALREADY_EXISTS", "Sinh viên đã được ghi nhận cho ngày này.");
    }

    @Transactional
    public WriteResult recordClassroomBiometric(String recordedBy, String studentId, String subjectId,
                                                LocalDate checkinDate, UUID classSessionId, String verificationMethod,
                                                String attendanceStatus, float livenessScore, float faceSimilarity,
                                                float faceConfidence, String modelVersion, String probeEmbeddingPgArray) {
        String name = db.sql("SELECT full_name FROM student WHERE student_id = :id AND deleted_at IS NULL FOR SHARE")
                .param("id", studentId).query(String.class).optional()
                .orElseThrow(() -> new ApiError(404, "NOT_FOUND", "Không tìm thấy sinh viên."));
        boolean enrolled = db.sql("SELECT EXISTS (SELECT 1 FROM enrollment WHERE subject_id = :subject AND student_id = :student)")
                .param("subject", subjectId).param("student", studentId).query(Boolean.class).single();
        if (!enrolled) throw new ApiError(422, "NOT_ENROLLED", "Sinh viên chưa ghi danh môn này.");

        var now = ZonedDateTime.now(LOCAL_ZONE);
        LocalDate date = checkinDate == null ? now.toLocalDate() : checkinDate;
        LocalTime time = now.toLocalTime().truncatedTo(ChronoUnit.SECONDS);
        String attStatus = "LATE".equals(attendanceStatus) ? "LATE" : "ON_TIME";
        var created = db.sql("""
                INSERT INTO checkin_history (
                    uuid, student_id, student_name, subject_id, checkin_date, checkin_time, recorded_by,
                    verification_method, attendance_status, class_session_id,
                    liveness_score, face_similarity, face_confidence, model_version, probe_embedding
                )
                VALUES (:uuid, :student, :name, :subject, :date, :time, :actor,
                        :method, :attStatus, :classSession, :liveness, :similarity, :confidence, :version,
                        cast(:probeEmbedding AS real[]))
                ON CONFLICT DO NOTHING RETURNING *
                """).param("uuid", UUID.randomUUID()).param("student", studentId).param("name", name)
                .param("subject", subjectId).param("date", date).param("time", time).param("actor", recordedBy)
                .param("method", verificationMethod).param("attStatus", attStatus)
                .param("classSession", classSessionId, Types.OTHER)
                .param("liveness", livenessScore).param("similarity", faceSimilarity).param("confidence", faceConfidence)
                .param("version", modelVersion)
                .param("probeEmbedding", probeEmbeddingPgArray, Types.VARCHAR)
                .query(Attendance::read).optional();
        if (created.isPresent()) return new WriteResult(created.orElseThrow(), true);
        Receipt existing = db.sql("""
                SELECT * FROM checkin_history
                WHERE subject_id = :subject AND checkin_date = :date AND student_id = :student AND deleted_at IS NULL
                LIMIT 1
                """).param("subject", subjectId).param("date", date).param("student", studentId)
                .query(Attendance::read).optional()
                .orElseThrow(() -> new ApiError(409, "CHECKIN_ALREADY_EXISTS", "Sinh viên đã được ghi nhận cho ngày này."));
        return new WriteResult(existing, false);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    PageResult<Receipt> history(Account actor, String subject, String student, LocalDate from, LocalDate to, int limit, int offset, String sort) {
        QueryParams.requirePage(limit, offset);
        if (from != null && to != null && from.isAfter(to)) throw ApiError.invalid("Khoảng ngày không hợp lệ.");

        String sql = """
                 FROM checkin_history c JOIN subject s USING (subject_id)
                 WHERE c.deleted_at IS NULL AND s.deleted_at IS NULL
                """;
        var parameters = new HashMap<String, Object>();
        if (!actor.isSuperAdmin()) {
            sql += " AND s.instructor_id = :actor";
            parameters.put("actor", actor.adminId());
        }
        if (!blank(subject)) {
            subjects.checkAccess(actor, subject, false);
            sql += " AND c.subject_id = :subject";
            parameters.put("subject", subject);
        }
        if (!blank(student)) {
            sql += " AND c.student_id = :student";
            parameters.put("student", student);
        }
        if (from != null) {
            sql += " AND c.checkin_date >= :dateFrom";
            parameters.put("dateFrom", from);
        }
        if (to != null) {
            sql += " AND c.checkin_date <= :dateTo";
            parameters.put("dateTo", to);
        }

        String order = QueryParams.orderBy(sort, SORT_COLUMNS, "c.checkin_id DESC", "Trường sắp xếp điểm danh không hợp lệ.");

        long total = db.sql("SELECT count(*)" + sql).params(parameters).query(Long.class).single();
        List<Receipt> items = db.sql("SELECT c.*" + sql + order + " LIMIT :limit OFFSET :offset")
                .params(parameters).param("limit", limit).param("offset", offset).query(Attendance::read).list();
        return new PageResult<>(items, total, limit, offset);
    }

    @Transactional
    void delete(Account actor, long checkinId) {
        String subject = db.sql("SELECT subject_id FROM checkin_history WHERE checkin_id = :id AND deleted_at IS NULL")
                .param("id", checkinId).query(String.class).optional().orElseThrow(Attendance::missing);
        subjects.checkAccess(actor, subject, true);
        int changed = db.sql("""
                UPDATE checkin_history SET deleted_at = now(), updated_at = now()
                WHERE checkin_id = :id AND deleted_at IS NULL
                """).param("id", checkinId).update();
        if (changed == 0) throw missing();
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Summary summary(Account actor, String subject, LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) throw ApiError.invalid("Khoảng ngày không hợp lệ.");
        subjects.checkAccess(actor, subject, false);
        String checkins = """
                FROM checkin_history c JOIN student st USING (student_id)
                WHERE c.subject_id = :subject AND c.deleted_at IS NULL AND st.deleted_at IS NULL
                    AND c.checkin_date BETWEEN coalesce(:dateFrom, '-infinity'::date) AND coalesce(:dateTo, 'infinity'::date)
                """;
        long total = db.sql("""
                SELECT count(DISTINCT d) FROM (
                    SELECT c.checkin_date AS d
                    FROM checkin_history c JOIN student st USING (student_id)
                    WHERE c.subject_id = :subject AND c.deleted_at IS NULL AND st.deleted_at IS NULL
                        AND c.checkin_date BETWEEN coalesce(:dateFrom, '-infinity'::date) AND coalesce(:dateTo, 'infinity'::date)
                    UNION
                    SELECT cs.session_date AS d
                    FROM class_session cs
                    WHERE cs.subject_id = :subject
                        AND cs.session_date BETWEEN coalesce(:dateFrom, '-infinity'::date) AND coalesce(:dateTo, 'infinity'::date)
                ) sessions
                """).param("subject", subject)
                .param("dateFrom", from, Types.DATE).param("dateTo", to, Types.DATE).query(Long.class).single();
        var items = db.sql("WITH checked AS (SELECT c.student_id, count(*) AS present " + checkins + " GROUP BY c.student_id)"
                        + """
                         SELECT st.student_id, st.full_name, coalesce(checked.present, 0) AS present
                         FROM enrollment e JOIN student st USING (student_id)
                         LEFT JOIN checked ON checked.student_id = st.student_id
                         WHERE e.subject_id = :subject AND st.deleted_at IS NULL
                         ORDER BY st.student_id
                        """).param("subject", subject).param("dateFrom", from, Types.DATE).param("dateTo", to, Types.DATE)
                .query((row, index) -> {
                    long present = row.getLong("present");
                    return new StudentTotal(row.getString("student_id"), row.getString("full_name"), present,
                            Math.max(0, total - present), total == 0 ? 0 : (double) present / total);
                }).list();
        return new Summary(subject, total, items);
    }

    private java.util.Optional<Receipt> byUuid(UUID uuid) {
        return db.sql("SELECT * FROM checkin_history WHERE uuid = :uuid")
                .param("uuid", uuid).query(Attendance::read).optional();
    }

    private static WriteResult replay(Input input, Receipt receipt) {
        if (!receipt.subjectId().equals(input.subjectId()) || !receipt.studentId().equals(input.studentId())
                || (input.checkinDate() != null && !receipt.checkinDate().equals(input.checkinDate()))
                || (input.checkinTime() != null && !receipt.checkinTime().equals(input.checkinTime()))) {
            throw new ApiError(409, "CHECKIN_UUID_CONFLICT", "Mã yêu cầu đã dùng cho một lượt khác.");
        }
        if (receipt.deletedAt() != null) {
            throw new ApiError(409, "CHECKIN_DELETED", "Lượt này đã bị xóa. Tải lại danh sách trước khi ghi lượt mới.");
        }
        return new WriteResult(receipt, false);
    }

    private java.util.Optional<ClassSessions.SessionRecord> findActiveSessionForDate(String subjectId, LocalDate date) {
        return db.sql("""
                SELECT cs.*, s.subject_name
                FROM class_session cs JOIN subject s USING (subject_id)
                WHERE cs.subject_id = :subject AND cs.session_date = :date AND cs.status = 'OPEN' AND s.deleted_at IS NULL
                ORDER BY cs.opened_at DESC LIMIT 1
                """).param("subject", subjectId).param("date", date)
                .query((row, idx) -> new ClassSessions.SessionRecord(
                        row.getObject("id", UUID.class), row.getString("subject_id"), row.getString("subject_name"),
                        row.getObject("session_date", LocalDate.class), row.getString("opened_by"),
                        row.getObject("opened_at", OffsetDateTime.class), row.getObject("late_after_at", OffsetDateTime.class),
                        row.getObject("closed_at", OffsetDateTime.class), row.getString("qr_secret"),
                        row.getString("status")))
                .optional();
    }

    private static Receipt read(ResultSet row, int index) throws SQLException {
        return new Receipt(row.getLong("checkin_id"), row.getObject("uuid", UUID.class),
                row.getString("student_id"), row.getString("student_name"), row.getString("subject_id"),
                row.getObject("checkin_date", LocalDate.class), row.getObject("checkin_time", LocalTime.class),
                "PRESENT", row.getString("attendance_status"), row.getString("verification_method"),
                row.getObject("liveness_score", Float.class), row.getObject("face_similarity", Float.class),
                row.getObject("updated_at", OffsetDateTime.class), row.getObject("deleted_at", OffsetDateTime.class));
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static ApiError missing() {
        return new ApiError(404, "NOT_FOUND", "Không tìm thấy lượt điểm danh.");
    }
}
