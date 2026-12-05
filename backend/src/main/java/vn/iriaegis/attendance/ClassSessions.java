package vn.iriaegis.attendance;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iriaegis.auth.Account;
import vn.iriaegis.catalog.Subjects;
import vn.iriaegis.web.ApiError;

@Service
public class ClassSessions {
    private static final ZoneId LOCAL_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final JdbcClient db;
    private final Subjects subjects;

    ClassSessions(JdbcClient db, Subjects subjects) {
        this.db = db;
        this.subjects = subjects;
    }

    public record RecentCheckin(long checkinId, String studentId, String studentName,
                                @JsonFormat(pattern = "HH:mm:ss") LocalTime checkinTime,
                                String attendanceStatus, String verificationMethod) {}

    public record SessionView(UUID sessionId, String subjectId, String subjectName, LocalDate sessionDate,
                              OffsetDateTime openedAt, OffsetDateTime lateAfterAt, OffsetDateTime closedAt,
                              String status, boolean isLateNow, String qrCode, int qrExpiresIn,
                              long presentCount, long lateCount, long totalEnrolled,
                              List<RecentCheckin> recent) {}

    public record PublicSession(UUID sessionId, String subjectId, String subjectName, LocalDate sessionDate,
                                String status, OffsetDateTime openedAt, OffsetDateTime lateAfterAt,
                                boolean isLateNow) {}

    public record SessionRecord(UUID id, String subjectId, String subjectName, LocalDate sessionDate,
                                String openedBy, OffsetDateTime openedAt, OffsetDateTime lateAfterAt,
                                OffsetDateTime closedAt, String qrSecret, String status) {
        public boolean isLate(Instant now) {
            return now.isAfter(lateAfterAt.toInstant());
        }
    }

    @Transactional
    public SessionView open(Account actor, String subjectId, Integer lateAfterMinutes) {
        if (subjectId == null || subjectId.isBlank()) {
            throw ApiError.invalid("Chọn môn học để mở phiên điểm danh.");
        }
        String subject = subjectId.strip();
        int grace = lateAfterMinutes == null ? 15 : lateAfterMinutes;
        if (grace < 1 || grace > 240) {
            throw ApiError.invalid("Thời gian tính đúng giờ phải từ 1 đến 240 phút.");
        }
        subjects.checkAccess(actor, subject, true);

        LocalDate today = ZonedDateTime.now(LOCAL_ZONE).toLocalDate();
        // Close any stale open session from a previous day so today's session opens cleanly.
        db.sql("""
                UPDATE class_session SET status = 'CLOSED', closed_at = now()
                WHERE subject_id = :subject AND status = 'OPEN' AND session_date < :today
                """).param("subject", subject).param("today", today).update();

        Optional<SessionRecord> existing = findOpenBySubject(subject);
        if (existing.isPresent()) {
            return toView(existing.orElseThrow());
        }

        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        OffsetDateTime openedAt = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        OffsetDateTime lateAfterAt = OffsetDateTime.ofInstant(now.plusSeconds(grace * 60L), ZoneOffset.UTC);
        String secret = QrTotp.newSecretHex();

        db.sql("""
                INSERT INTO class_session (id, subject_id, session_date, opened_by, opened_at, late_after_at, qr_secret, status)
                VALUES (:id, :subject, :date, :actor, :opened, :lateAfter, :secret, 'OPEN')
                """).param("id", id).param("subject", subject).param("date", today)
                .param("actor", actor.adminId()).param("opened", openedAt)
                .param("lateAfter", lateAfterAt).param("secret", secret).update();
        return toView(findById(id).orElseThrow());
    }

    @Transactional(readOnly = true)
    public Optional<SessionView> active(Account actor, String subjectId) {
        if (subjectId == null || subjectId.isBlank()) {
            throw ApiError.invalid("Thiếu mã môn học.");
        }
        String subject = subjectId.strip();
        subjects.checkAccess(actor, subject, false);
        return findOpenBySubject(subject).map(this::toView);
    }

    @Transactional
    public SessionView close(Account actor, UUID sessionId) {
        SessionRecord session = findById(sessionId)
                .orElseThrow(() -> new ApiError(404, "NOT_FOUND", "Không tìm thấy phiên điểm danh."));
        subjects.checkAccess(actor, session.subjectId(), true);
        db.sql("UPDATE class_session SET status = 'CLOSED', closed_at = coalesce(closed_at, now()) WHERE id = :id")
                .param("id", sessionId).update();
        return toView(findById(sessionId).orElseThrow());
    }

    @Transactional(readOnly = true)
    public PublicSession publicInfo(UUID sessionId) {
        SessionRecord session = findById(sessionId)
                .orElseThrow(() -> new ApiError(404, "NOT_FOUND", "Không tìm thấy phiên điểm danh."));
        return new PublicSession(session.id(), session.subjectId(), session.subjectName(),
                session.sessionDate(), session.status(), session.openedAt(), session.lateAfterAt(),
                session.isLate(Instant.now()));
    }

    public SessionRecord requireOpenQrSession(UUID sessionId, String qrCode) {
        SessionRecord session = findById(sessionId)
                .orElseThrow(() -> new ApiError(404, "NOT_FOUND", "Không tìm thấy phiên điểm danh."));
        LocalDate today = ZonedDateTime.now(LOCAL_ZONE).toLocalDate();
        if (!"OPEN".equals(session.status()) || session.sessionDate().isBefore(today)) {
            throw new ApiError(410, "SESSION_CLOSED", "Phiên điểm danh đã đóng.");
        }
        if (!QrTotp.verify(session.qrSecret(), qrCode, Instant.now().getEpochSecond())) {
            throw new ApiError(422, "QR_EXPIRED",
                    "Mã QR hoặc mã xác nhận đã hết hạn (xoay mỗi 20 giây). Hãy quét lại mã mới trên màn hình.");
        }
        return session;
    }

    public Optional<SessionRecord> findOpenBySubject(String subjectId) {
        LocalDate today = ZonedDateTime.now(LOCAL_ZONE).toLocalDate();
        return db.sql("""
                SELECT cs.*, s.subject_name
                FROM class_session cs JOIN subject s USING (subject_id)
                WHERE cs.subject_id = :subject AND cs.status = 'OPEN' AND cs.session_date >= :today AND s.deleted_at IS NULL
                ORDER BY cs.opened_at DESC LIMIT 1
                """).param("subject", subjectId).param("today", today).query(ClassSessions::read).optional();
    }

    public Optional<SessionRecord> findById(UUID id) {
        return db.sql("""
                SELECT cs.*, s.subject_name
                FROM class_session cs JOIN subject s USING (subject_id)
                WHERE cs.id = :id AND s.deleted_at IS NULL
                """).param("id", id).query(ClassSessions::read).optional();
    }

    private SessionView toView(SessionRecord s) {
        Instant now = Instant.now();
        long epoch = now.getEpochSecond();
        boolean open = "OPEN".equals(s.status());
        String qrCode = open ? QrTotp.codeFor(s.qrSecret(), epoch) : null;
        int qrExpiresIn = open ? QrTotp.secondsRemaining(epoch) : 0;

        long totalEnrolled = db.sql("""
                SELECT count(*) FROM enrollment e JOIN student st USING (student_id)
                WHERE e.subject_id = :subject AND st.deleted_at IS NULL
                """).param("subject", s.subjectId()).query(Long.class).single();

        long presentCount = db.sql("""
                SELECT count(*) FROM checkin_history c JOIN student st USING (student_id)
                WHERE c.subject_id = :subject AND c.checkin_date = :date AND c.deleted_at IS NULL AND st.deleted_at IS NULL
                """).param("subject", s.subjectId()).param("date", s.sessionDate()).query(Long.class).single();

        long lateCount = db.sql("""
                SELECT count(*) FROM checkin_history c JOIN student st USING (student_id)
                WHERE c.subject_id = :subject AND c.checkin_date = :date AND c.deleted_at IS NULL
                    AND st.deleted_at IS NULL AND c.attendance_status = 'LATE'
                """).param("subject", s.subjectId()).param("date", s.sessionDate()).query(Long.class).single();

        List<RecentCheckin> recent = db.sql("""
                SELECT c.checkin_id, c.student_id, c.student_name, c.checkin_time,
                       c.attendance_status, c.verification_method
                FROM checkin_history c
                WHERE c.subject_id = :subject AND c.checkin_date = :date AND c.deleted_at IS NULL
                ORDER BY c.checkin_id DESC LIMIT 12
                """).param("subject", s.subjectId()).param("date", s.sessionDate())
                .query((row, idx) -> new RecentCheckin(
                        row.getLong("checkin_id"), row.getString("student_id"), row.getString("student_name"),
                        row.getObject("checkin_time", LocalTime.class),
                        row.getString("attendance_status"), row.getString("verification_method")))
                .list();

        return new SessionView(s.id(), s.subjectId(), s.subjectName(), s.sessionDate(),
                s.openedAt(), s.lateAfterAt(), s.closedAt(), s.status(),
                open && s.isLate(now), qrCode, qrExpiresIn,
                presentCount, lateCount, totalEnrolled, recent);
    }

    private static SessionRecord read(java.sql.ResultSet row, int index) throws java.sql.SQLException {
        return new SessionRecord(
                row.getObject("id", UUID.class),
                row.getString("subject_id"),
                row.getString("subject_name"),
                row.getObject("session_date", LocalDate.class),
                row.getString("opened_by"),
                row.getObject("opened_at", OffsetDateTime.class),
                row.getObject("late_after_at", OffsetDateTime.class),
                row.getObject("closed_at", OffsetDateTime.class),
                row.getString("qr_secret"),
                row.getString("status"));
    }
}
