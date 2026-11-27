package vn.iriaegis.catalog;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import vn.iriaegis.auth.Account;
import vn.iriaegis.web.ApiError;

@Repository
public class Subjects {
    private final JdbcClient db;

    Subjects(JdbcClient db) {
        this.db = db;
    }

    record Page(List<Subject> items, long total, int limit, int offset) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    Page list(Account actor, int limit, int offset, String q, String status, String instructor, String sort) {
        if (limit < 1 || limit > 500 || offset < 0) {
            throw ApiError.invalid("limit phải nằm trong khoảng 1–500 và offset không được âm.");
        }
        List<String> filters = new ArrayList<>();
        filters.add("deleted_at IS NULL");
        Map<String, Object> params = new HashMap<>();
        if (actor.isSuperAdmin()) {
            if (instructor != null && !instructor.isBlank()) {
                filters.add("instructor_id = :instructor");
                params.put("instructor", instructor);
            }
        } else {
            filters.add("instructor_id = :instructor");
            params.put("instructor", actor.adminId());
        }
        if (status != null && !status.isBlank()) {
            filters.add("subject_status = :status");
            params.put("status", status);
        }
        if (q != null && !q.isBlank()) {
            filters.add("(strpos(lower(subject_name), lower(:q)) > 0 OR strpos(lower(subject_id), lower(:q)) > 0)");
            params.put("q", q.strip());
        }
        String where = " WHERE " + String.join(" AND ", filters);
        String order = orderBy(sort);
        long total = db.sql("SELECT count(*) FROM subject" + where).params(params).query(Long.class).single();
        List<Subject> items = db.sql("SELECT * FROM subject" + where + order + " LIMIT :limit OFFSET :offset")
                .params(params).param("limit", limit).param("offset", offset).query(Subjects::read).list();
        return new Page(items, total, limit, offset);
    }

    public Subject get(Account actor, String id) {
        return requireSubject(actor, id, false);
    }

    public void checkAccess(Account actor, String id, boolean lock) {
        requireSubject(actor, id, lock);
    }

    @Transactional
    Subject create(Account actor, JsonNode body) {
        SubjectInput input = SubjectInput.parse(body, null, actor);
        String id = SubjectInput.createId(body);
        validateInstructor(input.instructorId());
        return bind(db.sql("""
                INSERT INTO subject (subject_id, created_by, subject_name, time_slot,
                    instructor_id, subject_status, semester_start_date, semester_end_date)
                VALUES (:id, :actor, :name, :slot, :instructor, :status, :start, :end)
                ON CONFLICT (subject_id) DO NOTHING
                RETURNING *
                """).param("id", id).param("actor", actor.adminId()), input).query(Subjects::read).optional()
                .orElseThrow(() -> new ApiError(409, "CONFLICT", "Mã môn học đã tồn tại."));
    }

    @Transactional
    Subject update(Account actor, String id, JsonNode body) {
        Subject current = requireSubject(actor, id, true);
        SubjectInput input = SubjectInput.parse(body, current, actor);
        validateInstructor(input.instructorId());
        return bind(db.sql("""
                UPDATE subject SET subject_name = :name, time_slot = :slot, instructor_id = :instructor,
                    subject_status = :status, semester_start_date = :start, semester_end_date = :end, updated_at = now()
                WHERE subject_id = :id
                RETURNING *
                """).param("id", id), input).query(Subjects::read).single();
    }

    @Transactional
    void delete(Account actor, String id) {
        requireSubject(actor, id, true);
        db.sql("UPDATE subject SET deleted_at = now(), updated_at = now() WHERE subject_id = :id")
                .param("id", id).update();
    }

    private Subject requireSubject(Account actor, String id, boolean lock) {
        String suffix = lock ? " FOR UPDATE" : "";
        Subject subject = db.sql("SELECT * FROM subject WHERE subject_id = :id AND deleted_at IS NULL" + suffix)
                .param("id", id).query(Subjects::read).optional()
                .orElseThrow(() -> new ApiError(404, "NOT_FOUND", "Không tìm thấy môn học."));
        if (!actor.isSuperAdmin() && !actor.adminId().equals(subject.instructorId())) {
            throw new ApiError(403, "FORBIDDEN", "Bạn không phụ trách môn học này.");
        }
        return subject;
    }

    private void validateInstructor(String id) {
        if (id != null && !db.sql("SELECT EXISTS (SELECT 1 FROM admin_account WHERE admin_id = :id)")
                .param("id", id).query(Boolean.class).single()) {
            throw ApiError.invalid("Không tìm thấy tài khoản giảng viên.");
        }
    }

    private JdbcClient.StatementSpec bind(JdbcClient.StatementSpec statement, SubjectInput input) {
        return statement.param("name", input.name()).param("slot", input.timeSlot(), Types.VARCHAR)
                .param("instructor", input.instructorId(), Types.VARCHAR).param("status", input.status())
                .param("start", input.start(), Types.DATE).param("end", input.end(), Types.DATE);
    }

    private String orderBy(String sort) {
        boolean descending = sort.startsWith("-");
        String property = descending ? sort.substring(1) : sort;
        String column = switch (property) {
            case "subject_id" -> "subject_id";
            case "subject_name" -> "subject_name";
            case "updated_at" -> "updated_at";
            default -> throw ApiError.invalid("Trường sắp xếp môn học không hợp lệ.");
        };
        return " ORDER BY " + column + (descending ? " DESC" : " ASC")
                + ("subject_id".equals(column) ? "" : ", subject_id");
    }

    private static Subject read(ResultSet row, int index) throws SQLException {
        return new Subject(row.getString("subject_id"), row.getString("subject_name"),
                row.getString("time_slot"), row.getString("created_by"), row.getString("instructor_id"),
                row.getString("subject_status"), row.getObject("semester_start_date", LocalDate.class),
                row.getObject("semester_end_date", LocalDate.class), row.getObject("updated_at", OffsetDateTime.class));
    }
}
