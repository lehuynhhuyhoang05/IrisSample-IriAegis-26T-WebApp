package vn.iriaegis.studentportal;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iriaegis.web.ApiError;

@Service
public class StudentPortalService {
    private static final ZoneId LOCAL_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final JdbcClient db;
    private final BCryptPasswordEncoder passwords;

    StudentPortalService(JdbcClient db, BCryptPasswordEncoder passwords) {
        this.db = db;
        this.passwords = passwords;
    }

    public record CourseProgress(String subjectId, String subjectName, String timeSlot,
                                 long presentCount, long lateCount, long totalSessions,
                                 double attendanceRate, UUID activeSessionId, boolean checkedInActiveSession) {}

    public record Dashboard(StudentAuth.StudentProfile student, List<CourseProgress> courses) {}

    public record AttendanceItem(long checkinId, String subjectId, String subjectName, LocalDate checkinDate,
                                 @JsonFormat(pattern = "HH:mm:ss") LocalTime checkinTime,
                                 String attendanceStatus, String verificationMethod) {}

    @Transactional(readOnly = true)
    public Dashboard dashboard(String studentId) {
        StudentAuth.StudentProfile profile = db.sql("""
                SELECT st.student_id, st.full_name, st.email, st.phone,
                       EXISTS (SELECT 1 FROM student_face_embedding fe WHERE fe.student_id = st.student_id) AS has_face_template,
                       coalesce((SELECT fe.face_locked FROM student_face_embedding fe WHERE fe.student_id = st.student_id), false) AS face_locked
                FROM student st WHERE st.student_id = :id AND st.deleted_at IS NULL
                """).param("id", studentId).query((row, idx) -> new StudentAuth.StudentProfile(
                row.getString("student_id"), row.getString("full_name"), row.getString("email"),
                row.getString("phone"), row.getBoolean("has_face_template"), row.getBoolean("face_locked")))
                .optional().orElseThrow(() -> new ApiError(404, "NOT_FOUND", "Không tìm thấy hồ sơ sinh viên."));

        LocalDate today = ZonedDateTime.now(LOCAL_ZONE).toLocalDate();
        List<CourseProgress> courses = db.sql("""
                SELECT s.subject_id, s.subject_name, s.time_slot,
                       (SELECT count(DISTINCT d) FROM (
                           SELECT c.checkin_date AS d
                           FROM checkin_history c JOIN student st2 USING (student_id)
                           WHERE c.subject_id = s.subject_id AND c.deleted_at IS NULL AND st2.deleted_at IS NULL
                           UNION
                           SELECT cs.session_date AS d
                           FROM class_session cs
                           WHERE cs.subject_id = s.subject_id
                       ) held) AS total_sessions,
                       (SELECT count(*) FROM checkin_history c
                        WHERE c.subject_id = s.subject_id AND c.student_id = :student AND c.deleted_at IS NULL) AS present_count,
                       (SELECT count(*) FROM checkin_history c
                        WHERE c.subject_id = s.subject_id AND c.student_id = :student AND c.deleted_at IS NULL
                          AND c.attendance_status = 'LATE') AS late_count,
                       (SELECT cs.id FROM class_session cs
                        WHERE cs.subject_id = s.subject_id AND cs.status = 'OPEN' AND cs.session_date >= :today
                        ORDER BY cs.opened_at DESC LIMIT 1) AS active_session_id,
                       EXISTS (
                           SELECT 1 FROM class_session cs
                           JOIN checkin_history c
                             ON c.subject_id = cs.subject_id AND c.checkin_date = cs.session_date
                           WHERE cs.subject_id = s.subject_id AND cs.status = 'OPEN' AND cs.session_date >= :today
                             AND c.student_id = :student AND c.deleted_at IS NULL
                       ) AS checked_in_active_session
                FROM enrollment e
                JOIN subject s USING (subject_id)
                WHERE e.student_id = :student AND s.deleted_at IS NULL
                ORDER BY s.subject_id
                """).param("student", studentId).param("today", today).query((row, idx) -> {
            long total = row.getLong("total_sessions");
            long present = row.getLong("present_count");
            long late = row.getLong("late_count");
            double rate = total == 0 ? 1.0 : Math.min(1.0, (double) present / total);
            return new CourseProgress(
                    row.getString("subject_id"), row.getString("subject_name"), row.getString("time_slot"),
                    present, late, total, rate, row.getObject("active_session_id", UUID.class),
                    row.getBoolean("checked_in_active_session"));
        }).list();

        return new Dashboard(profile, courses);
    }

    @Transactional(readOnly = true)
    public List<AttendanceItem> history(String studentId) {
        return db.sql("""
                SELECT c.checkin_id, c.subject_id, s.subject_name, c.checkin_date, c.checkin_time,
                       c.attendance_status, c.verification_method
                FROM checkin_history c
                JOIN subject s USING (subject_id)
                WHERE c.student_id = :student AND c.deleted_at IS NULL AND s.deleted_at IS NULL
                ORDER BY c.checkin_date DESC, c.checkin_id DESC
                LIMIT 100
                """).param("student", studentId).query((row, idx) -> new AttendanceItem(
                row.getLong("checkin_id"), row.getString("subject_id"), row.getString("subject_name"),
                row.getObject("checkin_date", LocalDate.class), row.getObject("checkin_time", LocalTime.class),
                row.getString("attendance_status"), row.getString("verification_method"))).list();
    }

    @Transactional
    public void changePassword(String studentId, String currentPassword, String newPassword) {
        if (currentPassword == null || currentPassword.isEmpty() || newPassword == null || newPassword.length() < 6) {
            throw ApiError.invalid("Nhập mật khẩu hiện tại và mật khẩu mới tối thiểu 6 ký tự.");
        }
        if (newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiError.invalid("Mật khẩu mới tối đa 72 byte.");
        }
        String hash = db.sql("SELECT checkin_password_hash FROM student WHERE student_id = :id AND deleted_at IS NULL FOR UPDATE")
                .param("id", studentId).query(String.class).optional()
                .orElseThrow(() -> new ApiError(404, "NOT_FOUND", "Không tìm thấy sinh viên."));
        if (hash == null || !passwords.matches(currentPassword, hash)) {
            throw new ApiError(401, "INVALID_CREDENTIALS", "Mật khẩu hiện tại không đúng.");
        }
        db.sql("UPDATE student SET checkin_password_hash = :hash, updated_at = now(), seq = seq + 1 WHERE student_id = :id")
                .param("hash", passwords.encode(newPassword)).param("id", studentId).update();
        // Revoke all active student tokens so any stolen session is immediately invalidated.
        db.sql("DELETE FROM student_auth_session WHERE student_id = :id").param("id", studentId).update();
    }
}
