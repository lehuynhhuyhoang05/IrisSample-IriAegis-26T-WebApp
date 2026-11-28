package vn.iriaegis.enrollment;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import vn.iriaegis.auth.Account;
import vn.iriaegis.catalog.Subjects;
import vn.iriaegis.web.ApiError;
import vn.iriaegis.web.PageResult;
import vn.iriaegis.web.QueryParams;

@Service
class Students {
    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "student_id", "st.student_id",
            "full_name", "st.full_name",
            "updated_at", "st.updated_at");

    private final JdbcClient db;
    private final Subjects subjects;
    private final BCryptPasswordEncoder passwords;

    Students(JdbcClient db, Subjects subjects, BCryptPasswordEncoder passwords) {
        this.db = db;
        this.subjects = subjects;
        this.passwords = passwords;
    }

    record Student(String studentId, UUID uuid, String fullName, String email, String phone, String photoPath,
                   OffsetDateTime updatedAt, long seq, String enrollmentStatus, String className,
                   boolean hasFaceTemplate, boolean faceLocked) {}
    record Membership(String subjectId, String studentId, String enrollmentStatus) {}
    record Input(String studentId, String fullName, String email, String phone, String checkinPassword,
                 String subjectId, String className) {
        @Override public String toString() { return "StudentInput[redacted]"; }
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    PageResult<Student> list(Account actor, String subjectId, int limit, int offset, String q, String sort) {
        QueryParams.requirePage(limit, offset);
        var params = new HashMap<String, Object>();
        String source = " FROM student st";
        String where = " WHERE st.deleted_at IS NULL";
        String status = "NULL AS enrollment_status";
        if (subjectId != null) {
            subjects.checkAccess(actor, subjectId, false);
            source += " JOIN enrollment e USING (student_id)";
            where += " AND e.subject_id = :subject";
            status = "e.enrollment_status";
            params.put("subject", subjectId);
        } else if (!actor.isSuperAdmin()) {
            where += """
                     AND EXISTS (SELECT 1 FROM enrollment e JOIN subject su USING (subject_id)
                         WHERE e.student_id = st.student_id AND su.instructor_id = :actor AND su.deleted_at IS NULL)
                    """;
            params.put("actor", actor.adminId());
        }
        if (q != null && !q.isBlank()) {
            where += " AND strpos(lower(concat_ws(' ', st.student_id, st.full_name, st.email, st.phone)), lower(:q)) > 0";
            params.put("q", q.strip());
        }
        String order = QueryParams.orderBy(sort, SORT_COLUMNS, "st.student_id", "Trường sắp xếp sinh viên không hợp lệ.");
        long count = db.sql("SELECT count(*)" + source + where).params(params).query(Long.class).single();
        String hasFace = """
                EXISTS (SELECT 1 FROM student_face_embedding fe WHERE fe.student_id = st.student_id) AS has_face_template,
                coalesce((SELECT fe.face_locked FROM student_face_embedding fe WHERE fe.student_id = st.student_id), false) AS face_locked
                """;
        List<Student> rows = db.sql("SELECT st.*, " + status + ", " + hasFace + source + where + order + " LIMIT :limit OFFSET :offset")
                .params(params).param("limit", limit).param("offset", offset).query(Students::read).list();
        return new PageResult<>(rows, count, limit, offset);
    }

    Student detail(Account actor, String id) {
        Student student = find(id, false);
        if (!actor.isSuperAdmin() && !db.sql("""
                SELECT EXISTS (SELECT 1 FROM enrollment e JOIN subject su USING (subject_id)
                    WHERE e.student_id = :id AND su.instructor_id = :actor AND su.deleted_at IS NULL)
                """).param("id", id).param("actor", actor.adminId()).query(Boolean.class).single()) {
            throw new ApiError(403, "FORBIDDEN", "Sinh viên chưa ghi danh vào môn bạn phụ trách.");
        }
        return student;
    }

    @Transactional
    Student update(Account actor, String id, JsonNode data) {
        var existing = lockForProfileChange(actor, id);
        if (!data.isObject()) throw ApiError.invalid("Dữ liệu hồ sơ phải là một đối tượng.");
        String name = field(data, "full_name", existing.fullName(), 200);
        if (name == null) throw ApiError.invalid("Nhập họ tên sinh viên.");
        String email = checkedEmail(field(data, "email", existing.email(), 254));
        assertUniqueEmail(id, email);
        String phone = field(data, "phone", existing.phone(), 40);
        String path = field(data, "photo_path", existing.photoPath(), 1024);
        if (data.has("photo_path") && !java.util.Objects.equals(existing.photoPath(), path)) {
            throw ApiError.invalid("Dùng chức năng cập nhật ảnh để thay ảnh sinh viên.");
        }
        return db.sql("""
                UPDATE student SET full_name = :name, email = :email, phone = :phone, updated_at = now(), seq = seq + 1
                WHERE student_id = :id
                RETURNING *, NULL AS enrollment_status,
                    EXISTS (SELECT 1 FROM student_face_embedding fe WHERE fe.student_id = student.student_id) AS has_face_template,
                    coalesce((SELECT fe.face_locked FROM student_face_embedding fe WHERE fe.student_id = student.student_id), false) AS face_locked
                """).param("id", id).param("name", name).param("email", email, Types.VARCHAR)
                .param("phone", phone, Types.VARCHAR).query(Students::read).single();
    }

    @Transactional
    void resetPassword(Account actor, String id, String newPassword) {
        lockForProfileChange(actor, id);
        if (newPassword == null || newPassword.length() < 6) {
            throw ApiError.invalid("Mật khẩu điểm danh mới tối thiểu 6 ký tự.");
        }
        if (newPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw ApiError.invalid("Mật khẩu điểm danh tối đa 72 byte UTF-8.");
        }
        db.sql("UPDATE student SET checkin_password_hash = :hash, updated_at = now(), seq = seq + 1 WHERE student_id = :id")
                .param("id", id).param("hash", passwords.encode(newPassword)).update();
        db.sql("DELETE FROM student_auth_session WHERE student_id = :id").param("id", id).update();
    }

    @Transactional
    void delete(Account actor, String id) {
        lockForProfileChange(actor, id);
        db.sql("DELETE FROM student_auth_session WHERE student_id = :id").param("id", id).update();
        db.sql("UPDATE student SET deleted_at = now(), updated_at = now(), seq = seq + 1 WHERE student_id = :id")
                .param("id", id).update();
    }

    Student lockForProfileChange(Account actor, String id) {
        var student = find(id, true);
        if (actor.isSuperAdmin()) return student;
        var instructors = db.sql("""
                SELECT coalesce(su.instructor_id, '') FROM enrollment e JOIN subject su USING (subject_id)
                WHERE e.student_id = :id AND su.deleted_at IS NULL ORDER BY su.subject_id FOR SHARE OF su
                """).param("id", id).query(String.class).list();
        if (instructors.isEmpty() || instructors.stream().anyMatch(instructor -> !actor.adminId().equals(instructor))) {
            throw new ApiError(403, "FORBIDDEN", "Hồ sơ này cần Super Admin cập nhật hoặc xóa.");
        }
        return student;
    }

    private Student find(String id, boolean lock) {
        String sql = """
                SELECT st.*, NULL AS enrollment_status,
                    EXISTS (SELECT 1 FROM student_face_embedding fe WHERE fe.student_id = st.student_id) AS has_face_template,
                    coalesce((SELECT fe.face_locked FROM student_face_embedding fe WHERE fe.student_id = st.student_id), false) AS face_locked
                FROM student st WHERE student_id = :id AND deleted_at IS NULL
                """;
        return db.sql(sql + (lock ? " FOR UPDATE" : "")).param("id", id).query(Students::read).optional()
                .orElseThrow(() -> new ApiError(404, "NOT_FOUND", "Không tìm thấy sinh viên."));
    }

    @Transactional(propagation = Propagation.NESTED)
    Student create(Account actor, Input input) {
        String id = optional(input.studentId(), 80);
        String name = optional(input.fullName(), 200);
        String email = checkedEmail(optional(input.email(), 254));
        String phone = optional(input.phone(), 40);
        String subject = optional(input.subjectId(), 80);
        String className = optional(input.className(), 120);
        String password = input.checkinPassword();
        if (!QueryParams.isValidCode(id) || name == null) {
            throw ApiError.invalid("Nhập họ tên và mã sinh viên hợp lệ.");
        }
        if (password != null && password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw ApiError.invalid("Mật khẩu điểm danh tối đa 72 byte UTF-8.");
        }
        if (subject != null) subjects.checkAccess(actor, subject, true);
        assertUniqueEmail(id, email);
        Student student = db.sql("""
                INSERT INTO student (student_id, uuid, full_name, email, phone, checkin_password_hash, class_name)
                VALUES (:id, :uuid, :name, :email, :phone, :hash, :class)
                ON CONFLICT (student_id) DO NOTHING
                RETURNING *, NULL AS enrollment_status, false AS has_face_template, false AS face_locked
                """).param("id", id).param("uuid", UUID.randomUUID()).param("name", name)
                .param("email", email, Types.VARCHAR).param("phone", phone, Types.VARCHAR)
                .param("class", className, Types.VARCHAR)
                .param("hash", password == null || password.isBlank() ? null : passwords.encode(password), Types.VARCHAR)
                .query(Students::read).optional()
                .orElseThrow(() -> new ApiError(409, "CONFLICT", "Mã sinh viên đã tồn tại."));
        if (subject != null) insertMembership(subject, id, "Enrolled");
        return student;
    }

    @Transactional
    Membership enroll(Account actor, String subject, String student, String status) {
        subjects.checkAccess(actor, subject, false);
        String id = optional(student, 80);
        if (id == null) throw ApiError.invalid("Nhập mã sinh viên.");
        find(id, true);
        subjects.checkAccess(actor, subject, true);
        String value = optional(status, 80);
        return insertMembership(subject, id, value == null ? "Enrolled" : value);
    }

    @Transactional
    void remove(Account actor, String subject, String student) {
        subjects.checkAccess(actor, subject, false);
        find(student, true);
        subjects.checkAccess(actor, subject, true);
        int removed = db.sql("DELETE FROM enrollment WHERE subject_id = :subject AND student_id = :student")
                .param("subject", subject).param("student", student).update();
        if (removed == 0) throw new ApiError(404, "NOT_FOUND", "Sinh viên chưa ghi danh vào môn này.");
    }

    private Membership insertMembership(String subject, String student, String status) {
        int added = db.sql("""
                INSERT INTO enrollment (subject_id, student_id, enrollment_status)
                VALUES (:subject, :student, :status) ON CONFLICT DO NOTHING
                """).param("subject", subject).param("student", student).param("status", status).update();
        if (added == 0) throw new ApiError(409, "CONFLICT", "Sinh viên đã được ghi danh vào môn này.");
        return new Membership(subject, student, status);
    }

    private static String optional(String input, int maxLength) {
        return QueryParams.optionalText(input, maxLength, "Thông tin sinh viên vượt độ dài cho phép.");
    }

    private static String field(JsonNode data, String key, String current, int maxLength) {
        if (!data.has(key)) return current;
        JsonNode value = data.get(key);
        if (value.isNull()) return null;
        if (!value.isString()) throw ApiError.invalid("Giá trị " + key + " phải là chuỗi.");
        return optional(value.asString(), maxLength);
    }

    private void assertUniqueEmail(String studentId, String email) {
        if (email == null) return;
        String normalized = email.toLowerCase(java.util.Locale.ROOT);
        db.sql("SELECT pg_advisory_xact_lock(hashtext(:key))::text")
                .param("key", "iriaegis:student-email:" + normalized).query(String.class).optional();
        boolean taken = db.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM student
                    WHERE deleted_at IS NULL AND lower(email) = :email AND student_id <> :id
                )
                """).param("email", normalized).param("id", studentId).query(Boolean.class).single();
        if (taken) {
            throw new ApiError(409, "EMAIL_EXISTS", "Email này đã được dùng cho một hồ sơ sinh viên khác.");
        }
    }

    private static String checkedEmail(String email) {
        return QueryParams.optionalEmail(email, "Email sinh viên không hợp lệ.");
    }

    private static Student read(ResultSet row, int index) throws SQLException {
        return new Student(row.getString("student_id"), row.getObject("uuid", UUID.class),
                row.getString("full_name"), row.getString("email"), row.getString("phone"),
                row.getString("photo_path"), row.getObject("updated_at", OffsetDateTime.class),
                row.getLong("seq"), row.getString("enrollment_status"), row.getString("class_name"),
                row.getBoolean("has_face_template"), row.getBoolean("face_locked"));
    }
}
