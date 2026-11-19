package vn.iriaegis.catalog;

import java.sql.ResultSet;
import java.sql.SQLException;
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
import vn.iriaegis.auth.Account;
import vn.iriaegis.web.ApiError;

@Repository
class Subjects {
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
        String where = filters.isEmpty() ? "" : " WHERE " + String.join(" AND ", filters);
        String order = orderBy(sort);
        long total = db.sql("SELECT count(*) FROM subject" + where).params(params).query(Long.class).single();
        List<Subject> items = db.sql("SELECT * FROM subject" + where + order + " LIMIT :limit OFFSET :offset")
                .params(params).param("limit", limit).param("offset", offset).query(Subjects::read).list();
        return new Page(items, total, limit, offset);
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
