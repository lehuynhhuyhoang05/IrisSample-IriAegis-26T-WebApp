package vn.iriaegis.enrollment;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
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

@Service
class Students {
    private final JdbcClient db;
    private final Subjects subjects;
    private final BCryptPasswordEncoder passwords;

    Students(JdbcClient db, Subjects subjects, BCryptPasswordEncoder passwords) {
        this.db = db;
        this.subjects = subjects;
        this.passwords = passwords;
    }

    record Student(String studentId, UUID uuid, String fullName, String email, String phone, String photoPath,
                   OffsetDateTime updatedAt, long seq, String enrollmentStatus, String className) {}
    record Membership(String subjectId, String studentId, String enrollmentStatus) {}
    record Page(List<Student> items, long total, int limit, int offset) {}
    record Input(String studentId, String fullName, String email, String phone, String checkinPassword,
                 String subjectId, String className) {
        @Override public String toString() { return "StudentInput[redacted]"; }
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    Page list(Account actor, String subjectId, int limit, int offset, String q, String sort) {
        if (limit < 1 || limit > 500 || offset < 0) throw ApiError.invalid("Giới hạn phân trang không hợp lệ.");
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
        boolean descending = sort.startsWith("-");
        String column = switch (descending ? sort.substring(1) : sort) {
            case "student_id" -> "st.student_id";
            case "full_name" -> "st.full_name";
            case "updated_at" -> "st.updated_at";
            default -> throw ApiError.invalid("Trường sắp xếp sinh viên không hợp lệ.");
        };
        String order = " ORDER BY " + column + (descending ? " DESC" : " ASC")
                + ("st.student_id".equals(column) ? "" : ", st.student_id");
        long count = db.sql("SELECT count(*)" + source + where).params(params).query(Long.class).single();
        List<Student> rows = db.sql("SELECT st.*, " + status + source + where + order + " LIMIT :limit OFFSET :offset")
                .params(params).param("limit", limit).param("offset", offset).query(Students::read).list();
        return new Page(rows, count, limit, offset);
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
        String phone = field(data, "phone", existing.phone(), 40);
        String path = field(data, "photo_path", existing.photoPath(), 1024);
        if (data.has("photo_path") && !java.util.Objects.equals(existing.photoPath(), path)) {
            throw ApiError.invalid("Dùng chức năng cập nhật ảnh để thay ảnh sinh viên.");
        }
        return db.sql("""
                UPDATE student SET full_name = :name, email = :email, phone = :phone, updated_at = now(), seq = seq + 1
                WHERE student_id = :id RETURNING *, NULL AS enrollment_status
                """).param("id", id).param("name", name).param("email", email, Types.VARCHAR)
                .param("phone", phone, Types.VARCHAR).query(Students::read).single();
    }

    @Transactional
    void delete(Account actor, String id) {
        lockForProfileChange(actor, id);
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
        String sql = "SELECT st.*, NULL AS enrollment_status FROM student st WHERE student_id = :id AND deleted_at IS NULL";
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
        if (id == null || !id.matches("[A-Za-z0-9][A-Za-z0-9._-]*") || name == null) {
            throw ApiError.invalid("Nhập họ tên và mã sinh viên hợp lệ.");
        }
        if (password != null && password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw ApiError.invalid("Mật khẩu điểm danh tối đa 72 byte UTF-8.");
        }
        if (subject != null) subjects.checkAccess(actor, subject, true);
        Student student = db.sql("""
                INSERT INTO student (student_id, uuid, full_name, email, phone, checkin_password_hash, class_name)
                VALUES (:id, :uuid, :name, :email, :phone, :hash, :class)
                ON CONFLICT (student_id) DO NOTHING
                RETURNING *, NULL AS enrollment_status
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
        if (input == null || input.isBlank()) return null;
        String normalized = input.strip();
        if (normalized.length() > maxLength) throw ApiError.invalid("Thông tin sinh viên vượt độ dài cho phép.");
        return normalized;
    }

    private static String field(JsonNode data, String key, String current, int maxLength) {
        if (!data.has(key)) return current;
        JsonNode value = data.get(key);
        if (value.isNull()) return null;
        if (!value.isString()) throw ApiError.invalid("Giá trị " + key + " phải là chuỗi.");
        return optional(value.asString(), maxLength);
    }

    private static String checkedEmail(String email) {
        if (email != null && !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw ApiError.invalid("Email sinh viên không hợp lệ.");
        }
        return email;
    }

    private static Student read(ResultSet row, int index) throws SQLException {
        return new Student(row.getString("student_id"), row.getObject("uuid", UUID.class),
                row.getString("full_name"), row.getString("email"), row.getString("phone"),
                row.getString("photo_path"), row.getObject("updated_at", OffsetDateTime.class),
                row.getLong("seq"), row.getString("enrollment_status"), row.getString("class_name"));
    }
}
